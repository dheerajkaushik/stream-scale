package com.streamscale.orderservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamscale.orderservice.dto.OrderEvent;
import com.streamscale.orderservice.model.Order;
import com.streamscale.orderservice.repository.OrderRepository;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@SpringBootApplication
@EnableKafka
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    // --- CONFIGURATION: Consumer for reading results ---
    @Bean
    public ConsumerFactory<String, String> resultConsumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:29092");
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "order-result-group-main-fix");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> resultListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(resultConsumerFactory());
        return factory;
    }
}

// --- THE LISTENER SERVICE (Embedded) ---
@Service
class OrderResultConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderResultConsumer.class);

    @Autowired
    private OrderRepository orderRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Listen to 'order_result_topic' for the answer from Inventory
    @KafkaListener(topics = "order_result_topic", groupId = "order-result-group-main-fix", containerFactory = "resultListenerContainerFactory")
    public void consumeResult(String eventString) {
        LOGGER.info("\n\n✅ RESULT RECEIVED FROM INVENTORY: " + eventString + "\n");

        try {
            // Convert Text back to OrderEvent
            OrderEvent event = objectMapper.readValue(eventString, OrderEvent.class);

            // Extract the Order ID and the New Status
            Long orderId = event.getOrderDetails().getOrderId();
            String newStatus = event.getStatus(); // Should be "CONFIRMED"

            // Update the Database
            Optional<Order> orderOptional = orderRepository.findById(orderId);

            if (orderOptional.isPresent()) {
                Order order = orderOptional.get();
                order.setStatus(newStatus);
                orderRepository.save(order);
                LOGGER.info("✅ DATABASE UPDATED: Order #" + orderId + " is now " + newStatus);
            } else {
                LOGGER.error("❌ Order not found in DB: " + orderId);
            }

        } catch (Exception e) {
            LOGGER.error("Error processing result: " + e.getMessage());
        }
    }
}