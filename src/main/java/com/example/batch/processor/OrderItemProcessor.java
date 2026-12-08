package com.example.batch.processor;

import com.example.batch.dto.OrderInput;
import com.example.batch.exception.InvalidOrderException;
import com.example.batch.model.Order;
import com.example.batch.model.OrderStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * The chunk step's processor. Extends ValidatingProcessor, so the
 * TEMPLATE METHOD fixes the flow: validate() runs first, then
 * transform(). Validation failures throw InvalidOrderException, which
 * the step's skip policy turns into a skipped row instead of a
 * failed job.
 *
 * DEPENDENCY INJECTION: both discount strategies are constructor-
 * injected (as the DiscountStrategy interface, distinguished by
 * @Qualifier). The processor selects the strategy per order — this
 * selection is the STRATEGY pattern in use.
 */
@Component
public class OrderItemProcessor extends ValidatingProcessor<OrderInput, Order> {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final int BULK_THRESHOLD = 10;

    private final DiscountStrategy noDiscountStrategy;
    private final DiscountStrategy bulkDiscountStrategy;

    public OrderItemProcessor(
            @Qualifier("noDiscountStrategy") DiscountStrategy noDiscountStrategy,
            @Qualifier("bulkDiscountStrategy") DiscountStrategy bulkDiscountStrategy) {
        this.noDiscountStrategy = noDiscountStrategy;
        this.bulkDiscountStrategy = bulkDiscountStrategy;
    }

    @Override
    protected void validate(OrderInput input) {
        if (input.getQuantity() <= 0) {
            throw new InvalidOrderException(
                    "quantity must be > 0 for order " + input.getOrderId()
                            + " (was " + input.getQuantity() + ")");
        }
        if (input.getUnitPrice() == null
                || input.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOrderException(
                    "unitPrice must be > 0 for order " + input.getOrderId()
                            + " (was " + input.getUnitPrice() + ")");
        }
        if (input.getCustomerEmail() == null
                || !EMAIL_PATTERN.matcher(input.getCustomerEmail()).matches()) {
            throw new InvalidOrderException(
                    "invalid customerEmail for order " + input.getOrderId()
                            + " (was " + input.getCustomerEmail() + ")");
        }
    }

    @Override
    protected Order transform(OrderInput input) {
        BigDecimal totalAmount = input.getUnitPrice()
                .multiply(BigDecimal.valueOf(input.getQuantity()));

        // STRATEGY selection: bulk orders get the bulk rule, the rest pay full price.
        DiscountStrategy strategy = input.getQuantity() >= BULK_THRESHOLD
                ? bulkDiscountStrategy
                : noDiscountStrategy;
        BigDecimal discountedTotal = strategy.applyDiscount(input, totalAmount);
        BigDecimal discountApplied = totalAmount.subtract(discountedTotal);

        return Order.builder()
                .orderId(input.getOrderId())
                .customerName(input.getCustomerName())
                .customerEmail(input.getCustomerEmail())
                .productCode(input.getProductCode())
                .quantity(input.getQuantity())
                .unitPrice(input.getUnitPrice())
                .totalAmount(discountedTotal)
                .discountApplied(discountApplied)
                .status(OrderStatus.PROCESSED)
                .orderDate(input.getOrderDate())
                .build();
    }
}
