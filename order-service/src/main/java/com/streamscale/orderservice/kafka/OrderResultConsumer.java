//package com.streamscale.orderservice.kafka;
//
//import com.streamscale.orderservice.dto.OrderEvent;
//import com.streamscale.orderservice.model.Order;
//import com.streamscale.orderservice.repository.OrderRepository;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.stereotype.Service;
//
//@Service
//public class OrderResultConsumer {
//
//    private static final Logger LOGGER = LoggerFactory.getLogger(OrderResultConsumer.class);
//    private final OrderRepository orderRepository;
//
//    public OrderResultConsumer(OrderRepository orderRepository) {
//        this.orderRepository = orderRepository;
//    }
//
//    @KafkaListener(topics = "order_result_topic", groupId = "order-result-group")
//    public void consume(OrderEvent event) {
//        LOGGER.info(String.format("Result received in Order Service => %s", event.toString()));
//
//        // 1. Find the original order
//        Long orderId = event.getOrderDetails().getOrderId();
//        Order order = orderRepository.findById(orderId).orElseThrow();
//
//        // 2. Update status based on event
//        if("CONFIRMED".equals(event.getStatus())) {
//            order.setStatus("CONFIRMED");
//        } else if ("CANCELLED".equals(event.getStatus())) {
//            order.setStatus("CANCELLED");
//        }
//
//        // 3. Save to DB
//        orderRepository.save(order);
//        LOGGER.info("Order " + orderId + " status updated to: " + order.getStatus());
//    }
//}