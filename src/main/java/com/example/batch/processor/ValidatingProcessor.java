package com.example.batch.processor;

import org.springframework.batch.item.ItemProcessor;

/**
 * TEMPLATE METHOD pattern: the algorithm skeleton is fixed here and
 * cannot be changed by subclasses — every item is validated first,
 * then transformed. Subclasses only fill in the two steps.
 * The {@code final} on process() is what makes it a template method:
 * the order of the steps is part of the contract, not a suggestion.
 */
public abstract class ValidatingProcessor<I, O> implements ItemProcessor<I, O> {

    @Override
    public final O process(I item) throws Exception {
        validate(item);
        return transform(item);
    }

    /** Reject bad input (throw to skip the item, per the step's skip policy). */
    protected abstract void validate(I item);

    /** Convert a valid input into the output type. */
    protected abstract O transform(I item);
}
