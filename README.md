# Stock Reservations

A dependency-free Java 21 project for warehouse stock reservations. It models what happens when an order reserves stock, retries a request, cancels, or ships.

The central invariant is **available stock = on-hand stock ? reserved stock**. Reserving increases the reserved count, cancelling releases the reserved units, and shipping removes the units from both counts.

## Business rules

- Each order reserves a positive quantity of one SKU. A reservation reduces the available stock immediately.
- Repeating the same request with the same order ID returns its current state. Reusing the ID with a different SKU or quantity is rejected.
- Cancellation returns stock once. Shipment leaves the available count unchanged because the units were already reserved. A shipped or cancelled order cannot transition to the other final state.
- The inventory serializes updates within one JVM. Two orders cannot reserve the same last unit.

## Run with JDK 21

Run these commands from the project directory in PowerShell, Bash or a similar shell:

```text
javac -d out src/main/java/portfolio/stock/Inventory.java src/main/java/portfolio/stock/Demo.java src/test/java/portfolio/stock/InventoryChecks.java
java -cp out portfolio.stock.Demo
java -cp out portfolio.stock.InventoryChecks
```

Expected demo output:

```text
After reservations: 5 available
ORDER-101: CANCELLED
ORDER-102: SHIPPED
After cancellation and shipment: 8 available
```

The checks cover duplicate requests, conflicting reuse of an order ID, invalid input, insufficient stock, terminal state transitions, and two concurrent orders competing for the last unit.

## Code map

| File | Role |
| --- | --- |
| [Inventory.java](src/main/java/portfolio/stock/Inventory.java) | Stock counts and reservation lifecycle |
| [Demo.java](src/main/java/portfolio/stock/Demo.java) | Runnable example with synthetic orders |
| [InventoryChecks.java](src/test/java/portfolio/stock/InventoryChecks.java) | Executable checks with no extra dependencies |

## Scope and next step

This version keeps all state in memory and starts empty on every run. A future PostgreSQL version would use a transaction and a unique order ID constraint to preserve the same rules across multiple application instances.
