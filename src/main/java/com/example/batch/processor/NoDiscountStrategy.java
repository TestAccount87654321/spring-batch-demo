package com.example.batch.processor;

import com.example.batch.dto.OrderInput;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** STRATEGY: no discount — the customer pays the full amount. */
@Component("noDiscountStrategy")
public class NoDiscountStrategy implements DiscountStrategy {

    @Override
    public BigDecimal applyDiscount(OrderInput input, BigDecimal totalAmount) {
        return totalAmount;
    }
}
