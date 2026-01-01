package com.streamscale.inventoryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderEvent {
    private String message;
    private String status;
    private OrderDetails orderDetails;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OrderDetails {
        private Long orderId;
        private String item;
        private int quantity;
    }
}