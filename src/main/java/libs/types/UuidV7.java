package libs.types;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochRandomGenerator;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public record UuidV7(UUID javaUUID) implements Comparable<UuidV7>, Serializable {

    private static final TimeBasedEpochRandomGenerator GENERATOR = Generators.timeBasedEpochRandomGenerator();

    public UuidV7 {
        Objects.requireNonNull(javaUUID, "uuid");
        if (javaUUID.version() != 7 || javaUUID.variant() != 2) {
            throw new IllegalArgumentException("Expected a UUIDv7: " + javaUUID);
        }
    }

    public static UuidV7 generate() {
        return fromJavaUUID(GENERATOR.generate());
    }

    public static UuidV7 fromString(String value) {
        return fromJavaUUID(UUID.fromString(value));
    }

    public static UuidV7 fromJavaUUID(UUID uuid) {
        return new UuidV7(uuid);
    }

    @Override
    public int compareTo(UuidV7 other) {
        int comparison = Long.compareUnsigned(javaUUID.getMostSignificantBits(),
                other.javaUUID.getMostSignificantBits());
        return comparison != 0 ? comparison
                : Long.compareUnsigned(javaUUID.getLeastSignificantBits(), other.javaUUID.getLeastSignificantBits());
    }

    @Override
    public String toString() {
        return javaUUID.toString();
    }
}
