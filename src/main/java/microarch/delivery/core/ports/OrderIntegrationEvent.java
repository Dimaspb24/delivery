package microarch.delivery.core.ports;

import java.util.UUID;

public record OrderIntegrationEvent(UUID orderId, Type type) {

    public enum Type {
        ASSIGNED,
        COMPLETED
    }
}
