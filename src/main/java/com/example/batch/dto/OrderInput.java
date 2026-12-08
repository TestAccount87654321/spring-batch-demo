package com.example.batch.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One record as read from the CSV — the raw input to the chunk step.
 * Kept separate from the {@code Order} entity on purpose: the input
 * shape (flat CSV fields) is not the persisted shape (it gains a
 * computed totalAmount, a discount and a status in the processor).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderInput {

    private String orderId;
    private String customerName;
    private String customerEmail;
    private String productCode;
    private int quantity;
    private BigDecimal unitPrice;
    private LocalDate orderDate;
}
