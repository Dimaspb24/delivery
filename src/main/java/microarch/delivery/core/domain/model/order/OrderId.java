package microarch.delivery.core.domain.model.order;

import java.io.Serializable;
import java.util.Objects;
import libs.types.UuidV7;

public record OrderId(UuidV7 value) implements Comparable<OrderId>, Serializable {

    public OrderId {
        Objects.requireNonNull(value, "value");
    }

    public static OrderId fromString(String value) {
        return new OrderId(UuidV7.fromString(value));
    }

    @Override
    public int compareTo(OrderId other) {
        return value.compareTo(other.value);
    }
}
