package com.shihaotian.state;

/**
 * Terminal state: the money has been returned to the customer, either because a
 * paid order was cancelled or because a delivered order was returned.
 *
 * <p>No event is allowed. All methods are inherited from {@link OrderState},
 * so any further action is rejected and the state never changes.
 */
public final class RefundedState implements OrderState {

    @Override
    public String name() {
        return "REFUNDED";
    }
}
