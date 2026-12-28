# State Pattern POC — E-Commerce Order Lifecycle

![Java 8+](https://img.shields.io/badge/Java-8%2B-orange)
![JUnit 5](https://img.shields.io/badge/tests-37%20passing-brightgreen)
![Maven](https://img.shields.io/badge/build-Maven%203.9-blue)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

A proof of concept (POC) of the **State** design pattern built for the **SCP8** assignment.
The pattern source is [iluwatar/java-design-patterns](https://github.com/iluwatar/java-design-patterns);
the example is my own: a small **e-commerce order lifecycle** state machine written in plain Java 8
with zero runtime dependencies.

---

## 1. Assignment checklist

| # | Requirement | Where it is satisfied |
|---|---|---|
| 1 | Find the GitHub repository | [iluwatar/java-design-patterns](https://github.com/iluwatar/java-design-patterns); I studied its [State module](https://github.com/iluwatar/java-design-patterns/tree/master/state) |
| 2 | Choose a pattern, study it, implement an own example as a P.O.C. | **State pattern** → order lifecycle; source in [`src/main/java/com/shihaotian/state`](src/main/java/com/shihaotian/state), tests in [`src/test/java/com/shihaotian/state`](src/test/java/com/shihaotian/state), design notes in sections 2–6 |
| 3 | Push the implementation to your GitHub project | This repository: <https://github.com/123qwe339/java-state-pattern-poc> (no action needed for the USB-dongle alternative) |

---

## 2. The pattern in one minute

> **Intent (GoF):** allow an object to alter its behavior when its internal state changes.
> The object will appear to change its class. Also known as *Objects for States*.

The State pattern turns a finite state machine into objects. Instead of scattering
`switch (status)` blocks across the code base, each state becomes a class that knows
which events are legal and what the next state is. The context holds a reference to the
current state object and forwards every action to it.

| GoF participant | In this POC | Role |
|---|---|---|
| Context | `Order` | Holds the current state, delegates `pay()`, `ship()`, `deliver()`, `cancel()`, `refund()` to it |
| State | `OrderState` | Interface declaring the five events; default methods reject events a state does not allow |
| ConcreteState | `CreatedState`, `PaidState`, `ShippedState`, `DeliveredState`, `CancelledState`, `RefundedState` | Each implements only its legal events and calls `Order.transitionTo(next, event)` |
| Client | `App`, `OrderStateMachineTest` | Uses the public API only; can never assign a state directly |

**Why State fits this problem:** an order is a textbook finite state machine. An order
can be paid only when created, shipped only when paid, and refunded only when delivered.
Putting those rules in state classes means each rule exists in exactly one place, and
adding a new status does not require editing existing action methods (open/closed principle).

---

## 3. What I studied, and how my POC differs

### 3.1 The studied implementation (`iluwatar/java-design-patterns` → `state`)

The module models a mammoth whose mood alternates between two states:

- `State` declares `onEnterState()` and `observe()`.
- `PeacefulState` and `AngryState` implement those two methods and hold a reference to the `Mammoth`.
- `Mammoth.timePasses()` decides the next state with
  `if (state.getClass().equals(PeacefulState.class))`, then calls `changeStateTo(newState)`.
- The demo simply calls `timePasses()` twice to show the alternation.

**What I reused:** the three-part structure (State interface, ConcreteState classes,
Context holding the current state), delegation from the context to the current state,
and the idea of an `onEnterState()` hook. In my POC the hook became the audit trail:
every transition is recorded at the moment the state changes.

### 3.2 Where my implementation makes different decisions

| Topic | iluwatar `state` module | My POC | Why |
|---|---|---|---|
| Trigger surface | 2 methods: `timePasses()`, `observe()` | 5 event methods: `pay`, `ship`, `deliver`, `cancel`, `refund` | A real order has several distinct actions, each legal in a different subset of states |
| Who chooses the next state | Context (`Mammoth.timePasses()` contains an `if` on the concrete state class) | The state object itself, inside each event method | Keeps transition knowledge in one place per state; the context has no state `if`/`switch` at all |
| Illegal actions | Not modelled (every call is valid) | Rejected by default via `OrderState` default methods, which throw `IllegalOrderTransitionException` | Most of the complexity of a real workflow is in the actions that must be refused |
| Number of states | 2, cyclic (Peaceful ⇄ Angry) | 6, acyclic; 2 of them terminal | Models a one-way business lifecycle with final outcomes |
| Transition history | Only logged by `onEnterState()` via SLF4J | Stored as immutable `OrderTransition` values, exposed as an unmodifiable list | Makes the result testable and inspectable without a logging framework |
| Dependencies / Java level | Lombok, SLF4J, modern Java (`var`) | Java 8, no runtime dependencies | Runs in any lab environment, including a bare JDK 8 + Maven setup |

The key structural change is deliberate: in my POC the **context does not know the
concrete state classes**. `Order` only calls `state.pay(this)`; `PaidState` decides that
the next state is `ShippedState`. This is the variant the GoF book describes as having
state objects define their own successors.

---

## 4. The example: e-commerce order lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PAID : pay()
    CREATED --> CANCELLED : cancel()
    PAID --> SHIPPED : ship()
    PAID --> REFUNDED : cancel()
    SHIPPED --> DELIVERED : deliver()
    DELIVERED --> REFUNDED : refund()
    CANCELLED --> [*]
    REFUNDED --> [*]
```

### 4.1 Transition table

| Current state | `pay()` | `ship()` | `deliver()` | `cancel()` | `refund()` |
|---|---|---|---|---|---|
| `CREATED` | → `PAID` | rejected | rejected | → `CANCELLED` | rejected |
| `PAID` | rejected | → `SHIPPED` | rejected | → `REFUNDED` | rejected |
| `SHIPPED` | rejected | rejected | → `DELIVERED` | rejected | rejected |
| `DELIVERED` | rejected | rejected | rejected | rejected | → `REFUNDED` |
| `CANCELLED` | rejected | rejected | rejected | rejected | rejected |
| `REFUNDED` | rejected | rejected | rejected | rejected | rejected |

*rejected* = throws `IllegalOrderTransitionException`; the order keeps its state and no
audit entry is written.

### 4.2 Two business rules worth explaining

- **`CANCELLED` vs `REFUNDED`.** `CANCELLED` means the order was cancelled before any
  money was captured (only reachable from `CREATED`). `REFUNDED` means money was captured
  and has been returned; it is reachable from `PAID` (cancelling a paid order triggers a
  full refund) and from `DELIVERED` (return after delivery). Keeping the two outcomes
  separate preserves the financial meaning of what happened.
- **No cancellation in transit.** A `SHIPPED` order can only move to `DELIVERED`. In a
  real shop the customer would need a separate return process; that is intentionally out
  of scope for this POC.

---

## 5. Design

### 5.1 Class diagram

```mermaid
classDiagram
    class Order {
        -String id
        -String customer
        -BigDecimal totalAmount
        -OrderState state
        -List~OrderTransition~ history
        +pay()
        +ship()
        +deliver()
        +cancel()
        +refund()
        +getStateName() String
        +getHistory() List~OrderTransition~
        ~transitionTo(OrderState nextState, OrderEvent event)
    }

    class OrderState {
        <<interface>>
        +name() String
        +pay(Order order)
        +ship(Order order)
        +deliver(Order order)
        +cancel(Order order)
        +refund(Order order)
    }

    class CreatedState
    class PaidState
    class ShippedState
    class DeliveredState
    class CancelledState
    class RefundedState

    class OrderEvent {
        <<enumeration>>
        PAY
        SHIP
        DELIVER
        CANCEL
        REFUND
    }

    Order --> OrderState : current state
    OrderState <|.. CreatedState
    OrderState <|.. PaidState
    OrderState <|.. ShippedState
    OrderState <|.. DeliveredState
    OrderState <|.. CancelledState
    OrderState <|.. RefundedState
    Order ..> OrderTransition : records
    OrderTransition --> OrderEvent
```

### 5.2 The core mechanics in code

Delegation in the context — no state conditionals:

```java
public void pay() {
    state.pay(this);
}

void transitionTo(OrderState nextState, OrderEvent event) {
    OrderTransition transition = new OrderTransition(state.name(), event, nextState.name());
    this.state = nextState;
    this.history.add(transition);
}
```

A state enables only what it accepts; everything else falls through to the rejecting
default method on `OrderState`:

```java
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
```

`Order.transitionTo` is **package-private**, so application code cannot bypass the states
and assign an arbitrary state; only state objects in the same package can move an order.

Terminal states are deliberately empty: `CancelledState` and `RefundedState` only override
`name()`, so every action is rejected by the inherited default methods.

---

## 6. Project structure

```text
java-state-pattern-poc/
├── pom.xml                                         # Java 8, JUnit 5.10.2, runnable jar
├── README.md
├── LICENSE
├── .gitignore
└── src/
    ├── main/java/com/shihaotian/state/
    │   ├── App.java                                # runnable demo (3 scenarios)
    │   ├── Order.java                              # Context
    │   ├── OrderState.java                         # State interface with rejecting defaults
    │   ├── CreatedState.java                       # CREATED  : pay -> PAID, cancel -> CANCELLED
    │   ├── PaidState.java                          # PAID     : ship -> SHIPPED, cancel -> REFUNDED
    │   ├── ShippedState.java                       # SHIPPED  : deliver -> DELIVERED
    │   ├── DeliveredState.java                     # DELIVERED: refund -> REFUNDED
    │   ├── CancelledState.java                     # terminal
    │   ├── RefundedState.java                      # terminal
    │   ├── OrderEvent.java                         # PAY, SHIP, DELIVER, CANCEL, REFUND
    │   ├── OrderTransition.java                    # immutable audit-trail record
    │   └── IllegalOrderTransitionException.java    # carries orderId, currentState, event
    └── test/java/com/shihaotian/state/
        └── OrderStateMachineTest.java              # 37 tests
```

---

## 7. Build, run and test

**Prerequisites:** JDK 8 or newer and Maven 3.6+. Verified with JDK `1.8.0_181` and
Maven `3.9.9` on Windows 10 (2026-12-28).

```bash
# 1. Compile and run all tests
mvn clean test

# 2. Build the executable jar
mvn clean package

# 3. Run the demo
java -jar target/state-pattern-poc-1.0.0.jar
```

Expected test summary:

```text
Tests run: 37, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### 7.1 Test plan

| Test | Cases | What it proves |
|---|---|---|
| `followsTransitionTable` | 30 parameterized cases (6 states × 5 events) | Every cell of the transition table: legal event reaches the expected state and appends exactly one audit entry; illegal event throws, leaves state and history untouched |
| `newOrderStartsInCreatedState` | 1 | A new order starts in `CREATED` with an empty audit trail and preserved fields |
| `standardFlowProducesCompleteAuditTrail` | 1 | `CREATED → PAID → SHIPPED → DELIVERED → REFUNDED` produces the exact audit strings; `equals`/`hashCode` of `OrderTransition` work |
| `illegalTransitionCarriesStructuredDetails` | 1 | The exception exposes `orderId`, `currentState`, `event`, an exact message, and is an `IllegalStateException` |
| `rejectedEventLeavesStateAndHistoryUntouched` | 1 | A rejected event is side-effect free |
| `terminalStatesNeverChange` | 1 | `CANCELLED` and `REFUNDED` reject all five events |
| `historyIsUnmodifiable` | 1 | Callers cannot tamper with the audit trail through the returned list |
| `constructorRejectsInvalidArguments` | 1 | Blank id/customer, null amount and negative amount fail fast; zero is allowed |

`followsTransitionTable` derives all 30 cases from a single `expectedTransitions` table,
so adding a state or an event automatically extends the coverage instead of requiring 30
hand-written tests.

---

## 8. Demo output

Actual output of `java -jar target/state-pattern-poc-1.0.0.jar`:

```text
============================================================
 SCP8 - State Pattern POC: E-Commerce Order Lifecycle
============================================================

[Scenario 1] Happy path followed by a return for a refund
  ORD-1001 | Alice Chen | CNY 249.00
  created   -> CREATED
  pay()     -> PAID
  ship()    -> SHIPPED
  deliver() -> DELIVERED
  refund()  -> REFUNDED
  Audit trail:
    CREATED --PAY--> PAID
    PAID --SHIP--> SHIPPED
    SHIPPED --DELIVER--> DELIVERED
    DELIVERED --REFUND--> REFUNDED
  Rejected actions in the terminal state:
  pay()     -> rejected: Invalid transition for order ORD-1001: event PAY is not allowed while in state REFUNDED
  refund()  -> rejected: Invalid transition for order ORD-1001: event REFUND is not allowed while in state REFUNDED

[Scenario 2] Cancel an unpaid order
  ORD-1002 | Bob Wang | CNY 89.00
  created   -> CREATED
  ship()    -> rejected: Invalid transition for order ORD-1002: event SHIP is not allowed while in state CREATED
  cancel()  -> CANCELLED
  Audit trail:
    CREATED --CANCEL--> CANCELLED
  pay()     -> rejected: Invalid transition for order ORD-1002: event PAY is not allowed while in state CANCELLED

[Scenario 3] Cancel a paid order -> full refund
  ORD-1003 | Carol Li | CNY 520.00
  created   -> CREATED
  pay()     -> PAID
  cancel()  -> REFUNDED
  Audit trail:
    CREATED --PAY--> PAID
    PAID --CANCEL--> REFUNDED
  ship()    -> rejected: Invalid transition for order ORD-1003: event SHIP is not allowed while in state REFUNDED

All scenarios completed.
```

---

## 9. Trade-offs, limitations and possible extensions

**Trade-offs of this design**

- *One class per state.* Six states mean six small classes. That is readable and keeps each
  rule local, but a machine with dozens of states and one shared transition table would be
  more compact as an enum + table-driven configuration. I chose classes because the point
  of the POC is to demonstrate polymorphic state behavior.
- *Default rejection relies on inheritance.* `OrderState` uses Java 8 default methods to
  reject everything; new states override only what they accept. The upside is less
  boilerplate; the downside is that an omission fails at runtime (as a rejection) rather
  than at compile time. The parameterized matrix test covers every state/event pair, which
  compensates for this in practice.
- *New state object per transition.* State objects are stateless and cheap, so this is
  simple and safe. If allocation became measurable, states could be immutable singletons
  (Flyweight), at the cost of an extra indirection.

**Limitations of this POC**

- Not thread-safe. A real order service would load the order from a database, apply the
  event inside a transaction, and use optimistic locking (`@Version`) to handle concurrent
  requests.
- No persistence, no REST layer, no logging; the audit trail lives in memory only.
- Rejection is exception-based, which suits a single-process demo. A REST adapter would map
  `IllegalOrderTransitionException` to HTTP `409 Conflict` and could expose a
  `allowedActions()` method so the UI can disable impossible buttons.

**Extensions I would try next**

1. Add an `allowedEvents()` query on `OrderState` and use it in both the demo and the tests.
2. Introduce a `RETURNED` state and a return-authorization flow between `DELIVERED` and
   `REFUNDED`.
3. Persist the order and its audit trail (JPA or plain JDBC), then add a Spring Boot REST
   controller and compare the result with Spring Statemachine.

---

## 10. What I learned

Reading the iluwatar module made the pattern look simpler than it is: with two states and
no invalid operations, a single `if` in `Mammoth.timePasses()` is enough, so the
"pattern" is easy to miss. Building the order lifecycle forced me to answer the questions
the mammoth example avoids: which actions must be refused, which states are final, and
who is allowed to decide the next state. Moving every transition into the state class and
letting the context remain free of state conditionals was the step that made the State
pattern pay off. Testing the full state/event matrix also showed me that the real
specification of a state machine is its transition table — once that table is explicit,
both the README and the tests can be checked against it.

---

## 11. References

1. Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). *Design Patterns: Elements of
   Reusable Object-Oriented Software*. Addison-Wesley. Chapter 5 — State.
2. iluwatar. *Java Design Patterns* (GitHub repository).
   <https://github.com/iluwatar/java-design-patterns>
3. iluwatar. *State Pattern* module.
   <https://github.com/iluwatar/java-design-patterns/tree/master/state>
4. *State Pattern* on the Java Design Patterns website.
   <https://java-design-patterns.com/patterns/state/>
5. Freeman, E., & Robson, E. (2020). *Head First Design Patterns* (2nd ed.). O'Reilly.
   Chapter 10 — State of Things (the Gumball Machine example).
6. JUnit 5 User Guide. <https://junit.org/junit5/docs/current/user-guide/>

---

**Author:** Haotian Shi ([@123qwe339](https://github.com/123qwe339)) · Network 2302, SCP8 assignment · 2026
