package com.shihaotian.state;

/**
 * The customer has signed for the parcel.
 *
 * <p>Allowed events:
 * <ul>
 *   <li>{@code REFUND} &rarr; {@link RefundedState}: a return after delivery</li>
 * </ul>
 * Every other event is inherited from {@link OrderState} and rejected.
 */
public final class DeliveredState implements OrderState {

    @Override
    public String name() {
        return "DELIVERED";
    }

    @Override
    public void refund(Order order) {
        order.transitionTo(new RefundedState(), OrderEvent.REFUND);
    }
}
