package microarch.delivery.fixtures;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.order.Order;

public final class DeliveryFixtures {

    public static final Location DEFAULT_LOCATION = Location.mustCreate(4, 5);
    public static final Volume DEFAULT_VOLUME = Volume.mustCreate(5);

    private DeliveryFixtures() {
    }

    public static Order newOrder() {
        return Order.create(UUID.randomUUID(), DEFAULT_LOCATION, DEFAULT_VOLUME).getValueOrThrow();
    }

    public static Order newAssignedOrder() {
        var order = newOrder();
        order.assign().getOrElseThrow();
        return order;
    }

    public static Order newCompletedOrder() {
        var order = newAssignedOrder();
        order.complete().getOrElseThrow();
        return order;
    }

    public static Courier newCourier() {
        return newCourier("Маша");
    }

    public static Courier newCourier(String name) {
        return Courier.create(name, DEFAULT_LOCATION).getValueOrThrow();
    }

    public static Courier newCourierWithAssignment(UUID orderId, Volume volume) {
        var courier = newCourier();
        courier.assignOrder(orderId, volume, DEFAULT_LOCATION).getOrElseThrow();
        return courier;
    }
}
