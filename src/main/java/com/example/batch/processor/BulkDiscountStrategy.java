package com.example.batch.processor;

import com.example.batch.dto.OrderInput;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** STRATEGY: 10% off when the order is a bulk order (quantity >= 10). */
@Component("bulkDiscountStrategy")
public class BulkDiscountStrategy implements DiscountStrategy {

    private static final int BULK_THRESHOLD = 10;
    private static final BigDecimal BULK_FACTOR = new BigDecimal("0.90");

    @Override
    public BigDecimal applyDiscount(OrderInput input, BigDecimal totalAmount) {
        if (input.getQuantity() < BULK_THRESHOLD) {
            return totalAmount;
        }
        // Money is kept to 2 decimal places, HALF_UP — never leave a
        // repeating decimal in a persisted amount.
        return totalAmount.multiply(BULK_FACTOR).setScale(2, RoundingMode.HALF_UP);
    }
}
