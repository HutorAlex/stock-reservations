package portfolio.stock;

public final class Demo {
    public static void main(String[] args) {
        Inventory inventory = new Inventory();
        String sku = "PACK-01";
        inventory.receive(sku, 10);
        inventory.reserve("ORDER-101", sku, 3);
        inventory.reserve("ORDER-102", sku, 2);
        System.out.println("After reservations: " + inventory.available(sku) + " available");

        System.out.println("ORDER-101: " + inventory.cancel("ORDER-101").status());
        System.out.println("ORDER-102: " + inventory.ship("ORDER-102").status());
        System.out.println("After cancellation and shipment: " + inventory.available(sku) + " available");
    }
}
