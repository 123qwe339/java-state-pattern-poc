package com.shihaotian.state;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Context of the State pattern: an e-commerce order.
 *
 * <p>The order delegates every action to its current {@link OrderState} object.
 * It contains no {@code switch} or {@code if} statements on the state; the only
 * state-related code is {@link #transitionTo(OrderState, OrderEvent)}, which
 * swaps the state object and appends to the audit trail.
 *
 * <p>Instances are mutable and not thread-safe; concurrency control is outside
 * the scope of this proof of concept.
 */
public final class Order {

    private final String id;
    private final String customer;
    private final BigDecimal totalAmount;
    private final List<OrderTransition> history = new ArrayList<OrderTransition>();
    private OrderState state;

    /**
     * Creates a new order in the {@code CREATED} state.
     *
     * @param id          unique, non-blank order identifier
     * @param customer    non-blank customer name
     * @param totalAmount zero or positive amount
     */
    public Order(String id, String customer, BigDecimal totalAmount) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        if (customer == null || customer.trim().isEmpty()) {
            throw new IllegalArgumentException("customer must not be blank");
        }
        if (totalAmount == null || totalAmount.signum() < 0) {
            throw new IllegalArgumentException("totalAmount must be zero or positive");
        }
        this.id = id;
        this.customer = customer;
        this.totalAmount = totalAmount;
        this.state = new CreatedState();
    }

    public void pay() {
        state.pay(this);
    }

    public void ship() {
        state.ship(this);
    }

    public void deliver() {
        state.deliver(this);
    }

    public void cancel() {
        state.cancel(this);
    }

    public void refund() {
        state.refund(this);
    }

    /**
     * Package-private hook used only by state objects: moves the order to
     * {@code nextState} and records the transition. Keeping this method
     * package-private stops clients from bypassing the state objects and
     * assigning an arbitrary state.
     */
    void transitionTo(OrderState nextState, OrderEvent event) {
        Objects.requireNonNull(nextState, "nextState");
        Objects.requireNonNull(event, "event");
        OrderTransition transition = new OrderTransition(state.name(), event, nextState.name());
        this.state = nextState;
        this.history.add(transition);
    }

    public String getId() {
        return id;
    }

    public String getCustomer() {
        return customer;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public OrderState getState() {
        return state;
    }

    public String getStateName() {
        return state.name();
    }

    /** Returns an unmodifiable view of the audit trail, oldest transition first. */
    public List<OrderTransition> getHistory() {
        return Collections.unmodifiableList(history);
    }

    @Override
    public String toString() {
        return "Order{id='" + id + "', customer='" + customer + "', totalAmount=" + totalAmount
                + ", state=" + state.name() + "}";
    }
}
