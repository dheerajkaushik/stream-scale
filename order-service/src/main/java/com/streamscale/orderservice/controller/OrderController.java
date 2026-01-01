package com.streamscale.orderservice.controller;

import com.streamscale.orderservice.dto.OrderEvent;
import com.streamscale.orderservice.kafka.OrderProducer;
import com.streamscale.orderservice.model.Order;
import com.streamscale.orderservice.repository.OrderRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.CrossOrigin;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderProducer orderProducer;

    public OrderController(OrderRepository orderRepository, OrderProducer orderProducer) {
        this.orderRepository = orderRepository;
        this.orderProducer = orderProducer;
    }

    @PostMapping("/orders")
    public String placeOrder(@RequestBody Order order) {

        // 1. Save to Database (Status: PENDING)
        order.setStatus("PENDING");
        orderRepository.save(order);

        // 2. Create Event
        OrderEvent event = new OrderEvent();
        event.setStatus("PENDING");
        event.setMessage("Order is in pending status");
        event.setOrderDetails(new OrderEvent.OrderDetails(order.getId(), order.getItem(), order.getQuantity()));

        // 3. Send to Kafka
        orderProducer.sendMessage(event);

        return "Order placed successfully! Order ID: " + order.getId();
    }

    @GetMapping("/orders/{id}")
    public Order getOrder(@PathVariable Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }
}