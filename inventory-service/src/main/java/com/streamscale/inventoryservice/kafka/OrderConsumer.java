//package com.streamscale.inventoryservice.kafka;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.streamscale.inventoryservice.dto.OrderEvent;
//import com.streamscale.inventoryservice.model.Inventory;
//import com.streamscale.inventoryservice.repository.InventoryRepository;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.stereotype.Service;
//import java.util.Optional;
//
//@Service
//public class OrderConsumer {
//
//    private static final Logger LOGGER = LoggerFactory.getLogger(OrderConsumer.class);
//    private final InventoryRepository inventoryRepository;
//    private final KafkaTemplate<String, Object> kafkaTemplate; // Matches KafkaConfig
//    private final ObjectMapper objectMapper;
//
//    public OrderConsumer(InventoryRepository inventoryRepository, KafkaTemplate<String, Object> kafkaTemplate) {
//        this.inventoryRepository = inventoryRepository;
//        this.kafkaTemplate = kafkaTemplate;
//        this.objectMapper = new ObjectMapper();
//    }
//
//    // Use the Factory defined in KafkaConfig
//    @KafkaListener(topics = "order_topics", groupId = "stock-group-master-fix", containerFactory = "kafkaListenerContainerFactory")
//    public void consume(String eventString) {
//        LOGGER.info("\n\n✅ KAFKA MESSAGE RECEIVED: " + eventString);
//
//        if (eventString.contains("SELF_TEST")) return;
//
//        try {
//            OrderEvent event = objectMapper.readValue(eventString, OrderEvent.class);
//            String item = event.getOrderDetails().getItem();
//            int qtyRequested = event.getOrderDetails().getQuantity();
//
//            Optional<Inventory> inventoryEntry = inventoryRepository.findByItem(item);
//
//            if(inventoryEntry.isPresent()) {
//                Inventory inv = inventoryEntry.get();
//                if(inv.getQuantity() >= qtyRequested) {
//                    inv.setQuantity(inv.getQuantity() - qtyRequested);
//                    inventoryRepository.save(inv);
//                    LOGGER.info("Stock updated for " + item);
//                    event.setStatus("CONFIRMED");
//                    kafkaTemplate.send("order_result_topic", event);
//                } else {
//                    LOGGER.error("Out of stock for " + item);
//                    event.setStatus("CANCELLED");
//                    kafkaTemplate.send("order_result_topic", event);
//                }
//            } else {
//                LOGGER.error("Item not found: " + item);
//                event.setStatus("CANCELLED");
//                kafkaTemplate.send("order_result_topic", event);
//            }
//        } catch (Exception e) {
//            LOGGER.error("Error processing JSON: " + e.getMessage());
//        }
//    }
//}