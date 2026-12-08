package com.example.batch.reader;

import com.example.batch.dto.OrderInput;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * FACTORY pattern: the single place that knows how to build an order
 * reader. Callers ask for a reader for a given resource; they never
 * touch FlatFileItemReaderBuilder themselves. Swapping the input
 * format (e.g. fixed-width, JSON) means changing this factory only.
 *
 * The FieldSetMapper lambda is also a small ADAPTER: it adapts one
 * flat-file record (a FieldSet of raw strings) to the OrderInput the
 * rest of the step works with. It reads each field explicitly instead
 * of relying on BeanWrapper conversion, so LocalDate parsing is exact.
 */
@Component
public class OrderReaderFactory {

    public FlatFileItemReader<OrderInput> createReader(Resource resource) {
        return new FlatFileItemReaderBuilder<OrderInput>()
                .name("orderItemReader")
                .resource(resource)
                .linesToSkip(1) // skip the CSV header row
                .delimited()
                .names("orderId", "customerName", "customerEmail",
                        "productCode", "quantity", "unitPrice", "orderDate")
                .fieldSetMapper(fieldSet -> OrderInput.builder()
                        .orderId(fieldSet.readString("orderId"))
                        .customerName(fieldSet.readString("customerName"))
                        .customerEmail(fieldSet.readString("customerEmail"))
                        .productCode(fieldSet.readString("productCode"))
                        .quantity(fieldSet.readInt("quantity"))
                        .unitPrice(fieldSet.readBigDecimal("unitPrice"))
                        .orderDate(LocalDate.parse(fieldSet.readString("orderDate")))
                        .build())
                .build();
    }
}
