package com.example.batch.processor;

import com.example.batch.dto.OrderInput;

import java.math.BigDecimal;

/**
 * STRATEGY pattern: the discount rule is an interchangeable algorithm.
 * The processor picks a strategy per order and calls it; adding a new
 * rule (e.g. a loyalty discount) means adding one more implementation,
 * not editing the processor.
 */
public interface DiscountStrategy {

    /**
     * @param input       the order being processed (quantity etc. decide the rule)
     * @param totalAmount the undiscounted amount (quantity * unitPrice)
     * @return the amount the customer actually pays
     */
    BigDecimal applyDiscount(OrderInput input, BigDecimal totalAmount);
}
