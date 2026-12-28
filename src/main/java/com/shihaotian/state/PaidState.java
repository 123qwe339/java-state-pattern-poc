package com.shihaotian.state;

/**
 * Payment has been captured; the order waits for fulfilment.
 *
 * <p>Allowed events:
 * <ul>
 *   <li>{@code SHIP} &rarr; {@link ShippedState}</li>
 *   <li>{@code CANCEL} &rarr; {@link RefundedState}: the money was already
 *       captured, so cancelling at this point is a full refund</li>
 * </ul>
 * Every other event is inherited from {@link OrderState} and rejected.
 */
public final class PaidState implements OrderState {

    @Override
    public String name() {
        return "PAID";
    }

    @Override
    public void ship(Order order) {
        order.transitionTo(new ShippedState(), OrderEvent.SHIP);
    }

    @Override
    public void cancel(Order order) {
        order.transitionTo(new RefundedState(), OrderEvent.CANCEL);
    }
}
