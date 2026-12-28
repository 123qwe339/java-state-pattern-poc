package com.shihaotian.state;

/**
 * Thrown when an event is not allowed in the current state of an order.
 *
 * <p>Extends {@link IllegalStateException} because the caller's request is valid
 * in general but illegal for the object's current state. The exception carries
 * structured details (order id, current state, rejected event) so that callers
 * such as an HTTP layer can translate it into a meaningful error response.
 */
public class IllegalOrderTransitionException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    private final String orderId;
    private final String currentState;
    private final OrderEvent event;

    public IllegalOrderTransitionException(String orderId, String currentState, OrderEvent event) {
        super("Invalid transition for order " + orderId + ": event " + event
                + " is not allowed while in state " + currentState);
        this.orderId = orderId;
        this.currentState = currentState;
        this.event = event;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getCurrentState() {
        return currentState;
    }

    public OrderEvent getEvent() {
        return event;
    }
}
