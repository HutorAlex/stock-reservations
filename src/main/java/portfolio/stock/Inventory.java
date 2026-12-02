package portfolio.stock;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

public final class Inventory {
    public enum Status {
        RESERVED, SHIPPED, CANCELLED
    }

    public record Reservation(String orderId, String sku, int quantity, Status status) {}

    private final Map<String, Integer> onHand = new HashMap<>();
    private final Map<String, Integer> reserved = new HashMap<>();
    private final Map<String, Reservation> orders = new HashMap<>();

    public synchronized void receive(String sku, int quantity) {
        requireId(sku, "SKU");
        requirePositive(quantity);
        onHand.merge(sku, quantity, Math::addExact);
    }

    public synchronized Reservation reserve(String orderId, String sku, int quantity) {
        requireId(orderId, "Order ID");
        requireId(sku, "SKU");
        requirePositive(quantity);

        Reservation existing = orders.get(orderId);
        if (existing != null) {
            if (!existing.sku().equals(sku) || existing.quantity() != quantity) {
                throw new IllegalStateException("Order ID already belongs to a different request");
            }
            return existing;
        }

        int reservedQuantity = reserved.getOrDefault(sku, 0);
        if (onHand.getOrDefault(sku, 0) - reservedQuantity < quantity) {
            throw new IllegalStateException("Insufficient stock for " + sku);
        }

        Reservation reservation = new Reservation(orderId, sku, quantity, Status.RESERVED);
        reserved.put(sku, reservedQuantity + quantity);
        orders.put(orderId, reservation);
        return reservation;
    }

    public synchronized Reservation cancel(String orderId) {
        return transition(orderId, Status.CANCELLED);
    }

    public synchronized Reservation ship(String orderId) {
        return transition(orderId, Status.SHIPPED);
    }

    public synchronized int available(String sku) {
        requireId(sku, "SKU");
        return onHand.getOrDefault(sku, 0) - reserved.getOrDefault(sku, 0);
    }

    private Reservation transition(String orderId, Status target) {
        requireId(orderId, "Order ID");
        Reservation current = orders.get(orderId);
        if (current == null) {
            throw new NoSuchElementException("Unknown order: " + orderId);
        }
        if (current.status() == target) {
            return current;
        }
        if (current.status() != Status.RESERVED) {
            throw new IllegalStateException("Order is already " + current.status());
        }

        String sku = current.sku();
        int quantity = current.quantity();
        reserved.put(sku, reserved.get(sku) - quantity);
        if (target == Status.SHIPPED) {
            onHand.put(sku, onHand.get(sku) - quantity);
        }
        Reservation updated = new Reservation(orderId, current.sku(), current.quantity(), target);
        orders.put(orderId, updated);
        return updated;
    }

    private static void requireId(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }
}
