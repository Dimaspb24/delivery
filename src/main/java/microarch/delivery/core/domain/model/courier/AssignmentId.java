package microarch.delivery.core.domain.model.courier;

import java.io.Serializable;
import java.util.Objects;
import libs.types.UuidV7;

public record AssignmentId(UuidV7 value) implements Comparable<AssignmentId>, Serializable {

    public AssignmentId {
        Objects.requireNonNull(value, "value");
    }

    public static AssignmentId generate() {
        return new AssignmentId(UuidV7.generate());
    }

    @Override
    public int compareTo(AssignmentId other) {
        return value.compareTo(other.value);
    }
}
