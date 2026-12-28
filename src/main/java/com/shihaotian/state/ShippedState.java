package com.shihaotian.state;

/**
 * The parcel has left the warehouse and is on its way to the customer.
 *
 * <p>Allowed events:
 * <ul>
 *   <li>{@code DELIVER} &rarr; {@link DeliveredState}</li>
 * </ul>
 * The order can no longer be cancelled or refunded while it is in transit.
 * Every other event is inherited from {@link OrderState} and rejected.
 */
public final class ShippedState implements OrderState {

    @Override
    public String name() {
        return "SHIPPED";
    }

    @Override
    public void deliver(Order order) {
        order.transitionTo(new DeliveredState(), OrderEvent.DELIVER);
    }
}
