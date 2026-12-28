package com.shihaotian.state;

/**
 * State interface of the pattern (a.k.a. "Objects for States").
 *
 * <p>Every concrete state declares which events it accepts by overriding the
 * matching method. Events that are not overridden inherit the default method,
 * which rejects the operation with an {@link IllegalOrderTransitionException}.
 * Invalid transitions are therefore rejected by default: adding a new event to
 * this interface forces a conscious decision in every state that should allow it.
 *
 * <p>A state performs a transition by calling {@link Order#transitionTo(OrderState, OrderEvent)}.
 * The context {@link Order} never inspects the concrete state class.
 */
public interface OrderState {

    /** Human-readable name of this state, for example {@code PAID}. */
    String name();

    /** Handles the {@code PAY} event (create a payment for the order). */
    default void pay(Order order) {
        throw new IllegalOrderTransitionException(order.getId(), name(), OrderEvent.PAY);
    }

    /** Handles the {@code SHIP} event (hand the parcel to the carrier). */
    default void ship(Order order) {
        throw new IllegalOrderTransitionException(order.getId(), name(), OrderEvent.SHIP);
    }

    /** Handles the {@code DELIVER} event (the customer received the parcel). */
    default void deliver(Order order) {
        throw new IllegalOrderTransitionException(order.getId(), name(), OrderEvent.DELIVER);
    }

    /** Handles the {@code CANCEL} event (cancel the order). */
    default void cancel(Order order) {
        throw new IllegalOrderTransitionException(order.getId(), name(), OrderEvent.CANCEL);
    }

    /** Handles the {@code REFUND} event (return the money to the customer). */
    default void refund(Order order) {
        throw new IllegalOrderTransitionException(order.getId(), name(), OrderEvent.REFUND);
    }
}
