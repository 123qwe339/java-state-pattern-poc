package com.shihaotian.state;

/**
 * Events that can be applied to an {@link Order}.
 *
 * <p>Each event corresponds to one public action on the context. A state decides
 * whether the event is legal; legal events are recorded in the audit trail.
 */
public enum OrderEvent {
    PAY,
    SHIP,
    DELIVER,
    CANCEL,
    REFUND
}
