package com.example.batch;

import com.example.batch.dto.OrderInput;
import com.example.batch.exception.InvalidOrderException;
import com.example.batch.model.Order;
import com.example.batch.model.OrderStatus;
import com.example.batch.processor.BulkDiscountStrategy;
import com.example.batch.processor.DiscountStrategy;
import com.example.batch.processor.NoDiscountStrategy;
import com.example.batch.processor.OrderItemProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Plain unit test for the processor (Mockito). The chunk step is not
 * involved — this tests validate/transform and the strategy selection
 * in isolation.
 */
@ExtendWith(MockitoExtension.class)
class OrderItemProcessorTest {

    @Mock
    private DiscountStrategy noDiscountStrategy;

    @Mock
    private DiscountStrategy bulkDiscountStrategy;

    private OrderItemProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new OrderItemProcessor(noDiscountStrategy, bulkDiscountStrategy);
    }

    private OrderInput validInput(int quantity, BigDecimal unitPrice) {
        return OrderInput.builder()
                .orderId("ORD-TEST")
                .customerName("Test User")
                .customerEmail("test@example.com")
                .productCode("PROD-A100")
                .quantity(quantity)
                .unitPrice(unitPrice)
                .orderDate(LocalDate.of(2026, 12, 1))
                .build();
    }

    @Test
    void bulkOrder_usesBulkDiscountStrategy() throws Exception {
        OrderInput input = validInput(12, new BigDecimal("10.00"));
        when(bulkDiscountStrategy.applyDiscount(any(), any()))
                .thenReturn(new BigDecimal("108.00"));

        Order result = processor.process(input);

        assertThat(result.getTotalAmount()).isEqualByComparingTo(new BigDecimal("108.00"));
        assertThat(result.getDiscountApplied()).isEqualByComparingTo(new BigDecimal("12.00"));
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PROCESSED);
        verify(bulkDiscountStrategy).applyDiscount(any(), any());
        verifyNoInteractions(noDiscountStrategy);
    }

    @Test
    void smallOrder_usesNoDiscountStrategy() throws Exception {
        OrderInput input = validInput(2, new BigDecimal("25.50"));
        when(noDiscountStrategy.applyDiscount(any(), any()))
                .thenReturn(new BigDecimal("51.00"));

        Order result = processor.process(input);

        assertThat(result.getTotalAmount()).isEqualByComparingTo(new BigDecimal("51.00"));
        assertThat(result.getDiscountApplied()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(noDiscountStrategy).applyDiscount(any(), any());
        verifyNoInteractions(bulkDiscountStrategy);
    }

    @Test
    void bulkOrder_withRealStrategies_appliesTenPercentDiscount() throws Exception {
        OrderItemProcessor realProcessor =
                new OrderItemProcessor(new NoDiscountStrategy(), new BulkDiscountStrategy());

        Order result = realProcessor.process(validInput(12, new BigDecimal("10.00")));

        // 12 x 10.00 = 120.00, less 10% = 108.00; discount taken = 12.00.
        assertThat(result.getTotalAmount()).isEqualByComparingTo(new BigDecimal("108.00"));
        assertThat(result.getDiscountApplied()).isEqualByComparingTo(new BigDecimal("12.00"));
    }

    @Test
    void invalidOrder_quantityZero_throwsInvalidOrderException() {
        OrderInput input = validInput(0, new BigDecimal("10.00"));

        assertThatThrownBy(() -> processor.process(input))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("quantity");
    }

    @Test
    void invalidOrder_negativeUnitPrice_throwsInvalidOrderException() {
        OrderInput input = validInput(2, new BigDecimal("-5.00"));

        assertThatThrownBy(() -> processor.process(input))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("unitPrice");
    }

    @Test
    void invalidOrder_badEmail_throwsInvalidOrderException() {
        OrderInput input = validInput(2, new BigDecimal("10.00"));
        input.setCustomerEmail("not-an-email");

        assertThatThrownBy(() -> processor.process(input))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("customerEmail");
    }
}
