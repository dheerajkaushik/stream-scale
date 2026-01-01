package com.streamscale.inventoryservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamscale.inventoryservice.dto.OrderEvent;
import com.streamscale.inventoryservice.model.Inventory;
import com.streamscale.inventoryservice.repository.InventoryRepository;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@SpringBootApplication
@EnableKafka // Forces Kafka to start
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }

    // ======================================================
    // 1. CONFIGURATION (Directly in Main to ensure loading)
    // ======================================================

    @Bean
    public ProducerFactory<String, Object> producerFactory() {
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:29092");
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        return new DefaultKafkaProducerFactory<>(configProps);
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }

    @Bean
    public ConsumerFactory<String, String> consumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:29092");
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "stock-group-everything-in-main");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());
        return factory;
    }
}

// ======================================================
// 2. THE CONSUMER SERVICE (Inside the same file)
// ======================================================

@Service
class EmbeddedOrderConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmbeddedOrderConsumer.class);

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "order_topics", groupId = "stock-group-everything-in-main", containerFactory = "kafkaListenerContainerFactory")
    public void consume(String eventString) {
        LOGGER.info("\n\n✅ [MAIN FILE] MESSAGE RECEIVED: " + eventString + "\n");

        if (eventString.contains("SELF_TEST")) return;

        try {
            OrderEvent event = objectMapper.readValue(eventString, OrderEvent.class);
            String item = event.getOrderDetails().getItem();
            int qtyRequested = event.getOrderDetails().getQuantity();

            Optional<Inventory> inventoryEntry = inventoryRepository.findByItem(item);

            if(inventoryEntry.isPresent()) {
                Inventory inv = inventoryEntry.get();
                if(inv.getQuantity() >= qtyRequested) {
                    inv.setQuantity(inv.getQuantity() - qtyRequested);
                    inventoryRepository.save(inv);
                    LOGGER.info("Stock updated for " + item);
                    event.setStatus("CONFIRMED");
                    kafkaTemplate.send("order_result_topic", event);
                } else {
                    LOGGER.error("Out of stock for " + item);
                    event.setStatus("CANCELLED");
                    kafkaTemplate.send("order_result_topic", event);
                }
            } else {
                LOGGER.error("Item not found: " + item);
                event.setStatus("CANCELLED");
                kafkaTemplate.send("order_result_topic", event);
            }
        } catch (Exception e) {
            LOGGER.error("Error processing JSON: " + e.getMessage());
        }
    }
    // --- ADD THIS BEAN TO SEED THE DATABASE ---
    @Bean
    public org.springframework.boot.CommandLineRunner loadData(InventoryRepository repository) {
        return args -> {
            if (repository.findByItem("Laptop").isEmpty()) {
                Inventory laptop = new Inventory();
                laptop.setItem("Laptop");
                laptop.setQuantity(100);
                repository.save(laptop);
                System.out.println("--------------------------------------------");
                System.out.println("✅ STOCK ADDED: Added 100 Laptops to Database");
                System.out.println("--------------------------------------------");
            }
        };
    }
}