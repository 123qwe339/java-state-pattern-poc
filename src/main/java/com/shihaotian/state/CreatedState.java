package com.shihaotian.state;

/**
 * Initial state: the order exists but no payment has been captured yet.
 *
 * <p>Allowed events:
 * <ul>
 *   <li>{@code PAY} &rarr; {@link PaidState}</li>
 *   <li>{@code CANCEL} &rarr; {@link CancelledState}</li>
 * </ul>
 * Every other event is inherited from {@link OrderState} and rejected.
 */
public final class CreatedState implements OrderState {

    @Override
    public String name() {
        return "CREATED";
    }

    @Override
    public void pay(Order order) {
        order.transitionTo(new PaidState(), OrderEvent.PAY);
    }

    @Override
    public void cancel(Order order) {
        order.transitionTo(new CancelledState(), OrderEvent.CANCEL);
    }
}
