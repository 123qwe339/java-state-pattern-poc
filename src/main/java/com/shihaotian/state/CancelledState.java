package com.shihaotian.state;

/**
 * Terminal state: the order was cancelled before any payment was captured.
 *
 * <p>No event is allowed. All methods are inherited from {@link OrderState},
 * so any further action is rejected and the state never changes.
 */
public final class CancelledState implements OrderState {

    @Override
    public String name() {
        return "CANCELLED";
    }
}
