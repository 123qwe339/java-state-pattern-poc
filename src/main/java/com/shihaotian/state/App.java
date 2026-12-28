package com.shihaotian.state;

import java.math.BigDecimal;

/**
 * Runnable demonstration of the State pattern POC.
 *
 * <p>Run with {@code java -jar target/state-pattern-poc-1.0.0.jar} after
 * {@code mvn clean package}. The output is deterministic, so it can be compared
 * with the "Demo output" section of the README.
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        printBanner();
        scenarioStandardFlowAndReturn();
        scenarioCancelBeforePayment();
        scenarioCancelAfterPayment();
        System.out.println();
        System.out.println("All scenarios completed.");
    }

    private static void printBanner() {
        System.out.println("============================================================");
        System.out.println(" SCP8 - State Pattern POC: E-Commerce Order Lifecycle");
        System.out.println("============================================================");
    }

    private static void scenarioStandardFlowAndReturn() {
        System.out.println();
        System.out.println("[Scenario 1] Happy path followed by a return for a refund");
        Order order = new Order("ORD-1001", "Alice Chen", new BigDecimal("249.00"));
        printOrder(order);
        printStep("created", order);
        order.pay();
        printStep("pay()", order);
        order.ship();
        printStep("ship()", order);
        order.deliver();
        printStep("deliver()", order);
        order.refund();
        printStep("refund()", order);
        printHistory(order);
        System.out.println("  Rejected actions in the terminal state:");
        expectRejected("pay()", order::pay);
        expectRejected("refund()", order::refund);
    }

    private static void scenarioCancelBeforePayment() {
        System.out.println();
        System.out.println("[Scenario 2] Cancel an unpaid order");
        Order order = new Order("ORD-1002", "Bob Wang", new BigDecimal("89.00"));
        printOrder(order);
        printStep("created", order);
        expectRejected("ship()", order::ship);
        order.cancel();
        printStep("cancel()", order);
        printHistory(order);
        expectRejected("pay()", order::pay);
    }

    private static void scenarioCancelAfterPayment() {
        System.out.println();
        System.out.println("[Scenario 3] Cancel a paid order -> full refund");
        Order order = new Order("ORD-1003", "Carol Li", new BigDecimal("520.00"));
        printOrder(order);
        printStep("created", order);
        order.pay();
        printStep("pay()", order);
        order.cancel();
        printStep("cancel()", order);
        printHistory(order);
        expectRejected("ship()", order::ship);
    }

    private static void printOrder(Order order) {
        System.out.println("  " + order.getId() + " | " + order.getCustomer()
                + " | CNY " + order.getTotalAmount());
    }

    private static void printStep(String action, Order order) {
        System.out.println("  " + pad(action) + " -> " + order.getStateName());
    }

    private static void printHistory(Order order) {
        System.out.println("  Audit trail:");
        for (OrderTransition transition : order.getHistory()) {
            System.out.println("    " + transition);
        }
    }

    private static void expectRejected(String action, Runnable call) {
        try {
            call.run();
            System.out.println("  " + pad(action) + " -> UNEXPECTEDLY ACCEPTED");
        } catch (IllegalOrderTransitionException ex) {
            System.out.println("  " + pad(action) + " -> rejected: " + ex.getMessage());
        }
    }

    private static String pad(String text) {
        return String.format("%-9s", text);
    }
}
