package portfolio.stock;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

public final class InventoryChecks {
    public static void main(String[] args) throws Exception {
        preventsOversellingAndHandlesRetries();
        validatesInputAndState();
        allowsOnlyOneReservationForTheLastUnit();
        System.out.println("All inventory checks passed.");
    }

    private static void preventsOversellingAndHandlesRetries() {
        Inventory inventory = new Inventory();
        inventory.receive("BOX", 5);
        Inventory.Reservation first = inventory.reserve("A", "BOX", 3);
        check(first.equals(inventory.reserve("A", "BOX", 3)), "Retry changed reservation");
        check(inventory.available("BOX") == 2, "Retry deducted inventory twice");
        expect(IllegalStateException.class, () -> inventory.reserve("A", "BOX", 2));
        expect(IllegalStateException.class, () -> inventory.reserve("B", "BOX", 3));
        check(inventory.available("BOX") == 2, "Failed request changed stock");

        inventory.reserve("B", "BOX", 2);
        inventory.cancel("A");
        inventory.cancel("A");
        check(inventory.reserve("A", "BOX", 3).status() == Inventory.Status.CANCELLED,
                "Retry revived a cancelled order");
        check(inventory.ship("B").status() == Inventory.Status.SHIPPED, "Order did not ship");
        inventory.ship("B");
        expect(IllegalStateException.class, () -> inventory.cancel("B"));
        check(inventory.available("BOX") == 3, "Incorrect stock after terminal transitions");
    }

    private static void validatesInputAndState() {
        Inventory inventory = new Inventory();
        expect(IllegalArgumentException.class, () -> inventory.receive("", 1));
        expect(IllegalArgumentException.class, () -> inventory.receive("BOX", 0));
        expect(IllegalArgumentException.class, () -> inventory.reserve(null, "BOX", 1));
        expect(NoSuchElementException.class, () -> inventory.ship("UNKNOWN"));

        inventory.receive("BOX", Integer.MAX_VALUE);
        inventory.reserve("A", "BOX", 1);
        expect(ArithmeticException.class, () -> inventory.receive("BOX", 1));
        inventory.cancel("A");
        check(inventory.available("BOX") == Integer.MAX_VALUE, "Overflow corrupted stock");
    }

    private static void allowsOnlyOneReservationForTheLastUnit() throws Exception {
        Inventory inventory = new Inventory();
        inventory.receive("BOX", 1);
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var requests = List.of(
                    pool.submit(() -> tryReserve(inventory, "A", start)),
                    pool.submit(() -> tryReserve(inventory, "B", start)));
            start.countDown();
            int accepted = 0;
            for (var request : requests) {
                if (request.get()) {
                    accepted++;
                }
            }
            check(accepted == 1 && inventory.available("BOX") == 0, "Stock was oversold");
        }
    }

    private static boolean tryReserve(Inventory inventory, String orderId, CountDownLatch start)
            throws InterruptedException {
        start.await();
        try {
            inventory.reserve(orderId, "BOX", 1);
            return true;
        } catch (IllegalStateException expected) {
            return false;
        }
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw error;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
