package microarch.delivery.core.domain.model;

import jakarta.persistence.Embeddable;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import libs.ddd.ValueObject;
import libs.errs.Error;
import libs.errs.Guard;
import libs.errs.Result;
import lombok.Getter;

@Embeddable
@Getter
public final class Location extends ValueObject<Location> {

    private static final int MIN_COORDINATE = 1;
    private static final int MAX_COORDINATE = 10;

    private final int x;
    private final int y;

    protected Location() {
        this(MIN_COORDINATE, MIN_COORDINATE);
    }

    private Location(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public static Result<Location, Error> create(int x, int y) {
        var error = Guard.combine(Guard.againstOutOfRange(x, MIN_COORDINATE, MAX_COORDINATE, "x"),
                Guard.againstOutOfRange(y, MIN_COORDINATE, MAX_COORDINATE, "y"));
        if (error != null) {
            return Result.failure(error);
        }

        return Result.success(new Location(x, y));
    }

    public static Location mustCreate(int x, int y) {
        return create(x, y).getValueOrThrow();
    }

    public static Location random() {
        var random = ThreadLocalRandom.current();
        return new Location(random.nextInt(MIN_COORDINATE, MAX_COORDINATE + 1),
                random.nextInt(MIN_COORDINATE, MAX_COORDINATE + 1));
    }

    public int distanceTo(Location other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    @Override
    protected Iterable<Object> equalityComponents() {
        return List.of(x, y);
    }
}
