package com.shihaotian.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the order lifecycle state machine.
 *
 * <p>The parameterized {@code followsTransitionTable} test is the core of the
 * suite: it checks all 6 states x 5 events = 30 combinations against the
 * transition table documented in the README. The remaining tests cover
 * construction, the audit trail and error reporting.
 */
class OrderStateMachineTest {

    private static final List<String> STATES = Arrays.asList(
            "CREATED", "PAID", "SHIPPED", "DELIVERED", "CANCELLED", "REFUNDED");

    private static Order newOrder() {
        return new Order("ORD-1001", "Alice Chen", new BigDecimal("249.00"));
    }

    /** Builds an order in the requested state using only its public API. */
    private static Order orderIn(String state) {
        Order order = newOrder();
        if ("CREATED".equals(state)) {
            return order;
        }
        switch (state) {
            case "PAID":
                order.pay();
                break;
            case "SHIPPED":
                order.pay();
                order.ship();
                break;
            case "DELIVERED":
                order.pay();
                order.ship();
                order.deliver();
                break;
            case "CANCELLED":
                order.cancel();
                break;
            case "REFUNDED":
                order.pay();
                order.ship();
                order.deliver();
                order.refund();
                break;
            default:
                throw new IllegalArgumentException("Unknown state: " + state);
        }
        return order;
    }

    private static void apply(Order order, OrderEvent event) {
        switch (event) {
            case PAY:
                order.pay();
                break;
            case SHIP:
                order.ship();
                break;
            case DELIVER:
                order.deliver();
                break;
            case CANCEL:
                order.cancel();
                break;
            case REFUND:
                order.refund();
                break;
            default:
                throw new IllegalArgumentException("Unknown event: " + event);
        }
    }

    /** Expected transitions for a state; absent events are expected to be rejected. */
    private static Map<OrderEvent, String> expectedTransitions(String state) {
        Map<OrderEvent, String> transitions = new EnumMap<OrderEvent, String>(OrderEvent.class);
        switch (state) {
            case "CREATED":
                transitions.put(OrderEvent.PAY, "PAID");
                transitions.put(OrderEvent.CANCEL, "CANCELLED");
                break;
            case "PAID":
                transitions.put(OrderEvent.SHIP, "SHIPPED");
                transitions.put(OrderEvent.CANCEL, "REFUNDED");
                break;
            case "SHIPPED":
                transitions.put(OrderEvent.DELIVER, "DELIVERED");
                break;
            case "DELIVERED":
                transitions.put(OrderEvent.REFUND, "REFUNDED");
                break;
            case "CANCELLED":
            case "REFUNDED":
                break;
            default:
                throw new IllegalArgumentException("Unknown state: " + state);
        }
        return transitions;
    }

    static Stream<Arguments> transitionMatrix() {
        List<Arguments> cases = new ArrayList<Arguments>();
        for (String state : STATES) {
            Map<OrderEvent, String> allowed = expectedTransitions(state);
            for (OrderEvent event : OrderEvent.values()) {
                String outcome = allowed.containsKey(event) ? allowed.get(event) : "REJECTED";
                cases.add(Arguments.of(state, event, outcome));
            }
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "[{index}] {0} + {1} => {2}")
    @MethodSource("transitionMatrix")
    void followsTransitionTable(String startingState, OrderEvent event, String expectedOutcome) {
        Order order = orderIn(startingState);
        int historyBefore = order.getHistory().size();

        if ("REJECTED".equals(expectedOutcome)) {
            IllegalOrderTransitionException ex = assertThrows(IllegalOrderTransitionException.class,
                    () -> apply(order, event));
            assertEquals(startingState, order.getStateName(), "state must stay unchanged");
            assertEquals(historyBefore, order.getHistory().size(), "no audit entry for a rejected event");
            assertEquals(startingState, ex.getCurrentState());
            assertEquals(event, ex.getEvent());
        } else {
            apply(order, event);
            assertEquals(expectedOutcome, order.getStateName());
            assertEquals(historyBefore + 1, order.getHistory().size());
            OrderTransition last = order.getHistory().get(order.getHistory().size() - 1);
            assertEquals(startingState, last.getFromState());
            assertEquals(event, last.getEvent());
            assertEquals(expectedOutcome, last.getToState());
        }
    }

    @Test
    void newOrderStartsInCreatedState() {
        Order order = newOrder();
        assertEquals("ORD-1001", order.getId());
        assertEquals("Alice Chen", order.getCustomer());
        assertEquals(new BigDecimal("249.00"), order.getTotalAmount());
        assertEquals("CREATED", order.getStateName());
        assertTrue(order.getHistory().isEmpty());
    }

    @Test
    void standardFlowProducesCompleteAuditTrail() {
        Order order = newOrder();
        order.pay();
        order.ship();
        order.deliver();
        order.refund();

        assertEquals("REFUNDED", order.getStateName());

        List<String> trail = new ArrayList<String>();
        for (OrderTransition transition : order.getHistory()) {
            trail.add(transition.toString());
        }
        assertEquals(Arrays.asList(
                "CREATED --PAY--> PAID",
                "PAID --SHIP--> SHIPPED",
                "SHIPPED --DELIVER--> DELIVERED",
                "DELIVERED --REFUND--> REFUNDED"), trail);

        OrderTransition last = order.getHistory().get(order.getHistory().size() - 1);
        OrderTransition expected = new OrderTransition("DELIVERED", OrderEvent.REFUND, "REFUNDED");
        assertEquals(expected, last);
        assertEquals(expected.hashCode(), last.hashCode());
    }

    @Test
    void illegalTransitionCarriesStructuredDetails() {
        Order order = newOrder();
        IllegalOrderTransitionException ex = assertThrows(IllegalOrderTransitionException.class,
                order::deliver);

        assertEquals("ORD-1001", ex.getOrderId());
        assertEquals("CREATED", ex.getCurrentState());
        assertEquals(OrderEvent.DELIVER, ex.getEvent());
        assertEquals("Invalid transition for order ORD-1001: event DELIVER is not allowed "
                + "while in state CREATED", ex.getMessage());
        assertTrue(ex instanceof IllegalStateException);
    }

    @Test
    void rejectedEventLeavesStateAndHistoryUntouched() {
        Order order = newOrder();
        assertThrows(IllegalOrderTransitionException.class, order::ship);
        assertEquals("CREATED", order.getStateName());
        assertTrue(order.getHistory().isEmpty());
    }

    @Test
    void terminalStatesNeverChange() {
        String[] terminalStates = {"CANCELLED", "REFUNDED"};
        for (String terminal : terminalStates) {
            for (OrderEvent event : OrderEvent.values()) {
                Order order = orderIn(terminal);
                int historySize = order.getHistory().size();
                assertThrows(IllegalOrderTransitionException.class, () -> apply(order, event),
                        terminal + " must reject " + event);
                assertEquals(terminal, order.getStateName());
                assertEquals(historySize, order.getHistory().size());
            }
        }
    }

    @Test
    void historyIsUnmodifiable() {
        Order order = newOrder();
        order.pay();
        List<OrderTransition> history = order.getHistory();
        assertEquals(1, history.size());
        assertThrows(UnsupportedOperationException.class,
                () -> history.add(new OrderTransition("PAID", OrderEvent.SHIP, "SHIPPED")));
    }

    @Test
    void constructorRejectsInvalidArguments() {
        BigDecimal ten = new BigDecimal("10.00");
        assertThrows(IllegalArgumentException.class, () -> new Order(null, "Alice", ten));
        assertThrows(IllegalArgumentException.class, () -> new Order("   ", "Alice", ten));
        assertThrows(IllegalArgumentException.class, () -> new Order("ORD-1", null, ten));
        assertThrows(IllegalArgumentException.class, () -> new Order("ORD-1", "  ", ten));
        assertThrows(IllegalArgumentException.class, () -> new Order("ORD-1", "Alice", null));
        assertThrows(IllegalArgumentException.class,
                () -> new Order("ORD-1", "Alice", new BigDecimal("-0.01")));

        // A zero amount is valid (for example a free gift) and must still start in CREATED.
        Order freeOrder = new Order("ORD-2", "Alice", BigDecimal.ZERO);
        assertEquals("CREATED", freeOrder.getStateName());
        assertEquals(0, freeOrder.getTotalAmount().compareTo(BigDecimal.ZERO));
    }
}
