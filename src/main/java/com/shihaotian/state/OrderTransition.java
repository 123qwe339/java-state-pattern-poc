package com.shihaotian.state;

import java.util.Objects;

/**
 * Immutable record of one legal state transition, for example
 * {@code PAID --SHIP--> SHIPPED}.
 *
 * <p>The audit trail is an addition over the textbook pattern: it makes the
 * history of an order observable without duplicating transition knowledge in
 * the context.
 */
public final class OrderTransition {

    private final String fromState;
    private final OrderEvent event;
    private final String toState;

    public OrderTransition(String fromState, OrderEvent event, String toState) {
        this.fromState = Objects.requireNonNull(fromState, "fromState");
        this.event = Objects.requireNonNull(event, "event");
        this.toState = Objects.requireNonNull(toState, "toState");
    }

    public String getFromState() {
        return fromState;
    }

    public OrderEvent getEvent() {
        return event;
    }

    public String getToState() {
        return toState;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof OrderTransition)) {
            return false;
        }
        OrderTransition that = (OrderTransition) other;
        return fromState.equals(that.fromState)
                && event == that.event
                && toState.equals(that.toState);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fromState, event, toState);
    }

    @Override
    public String toString() {
        return fromState + " --" + event + "--> " + toState;
    }
}
