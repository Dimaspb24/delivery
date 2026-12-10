package microarch.delivery.core.domain.model;

import jakarta.persistence.Embeddable;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import libs.ddd.ValueObject;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Embeddable
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Location extends ValueObject<Location> {

    private static final int MIN_COORDINATE = 0;
    private static final int MIN_RANDOM_COORDINATE = 1;
    private static final int MAX_RANDOM_COORDINATE = 10;

    private final int x;
    private final int y;

    protected Location() {
        this(MIN_COORDINATE, MIN_COORDINATE);
    }

    public static Result<Location, Error> create(int x, int y) {
        if (x < MIN_COORDINATE) {
            return Result.failure(GeneralErrors.valueMustBeGreaterOrEqual("x", x, MIN_COORDINATE));
        }
        if (y < MIN_COORDINATE) {
            return Result.failure(GeneralErrors.valueMustBeGreaterOrEqual("y", y, MIN_COORDINATE));
        }

        return Result.success(new Location(x, y));
    }

    public static Location mustCreate(int x, int y) {
        return create(x, y).getValueOrThrow();
    }

    public static Location random() {
        var random = ThreadLocalRandom.current();
        return new Location(random.nextInt(MIN_RANDOM_COORDINATE, MAX_RANDOM_COORDINATE + 1),
                random.nextInt(MIN_RANDOM_COORDINATE, MAX_RANDOM_COORDINATE + 1));
    }

    public long distanceTo(Location other) {
        return Math.abs((long) x - other.x) + Math.abs((long) y - other.y);
    }

    @Override
    protected Iterable<Object> equalityComponents() {
        return List.of(x, y);
    }
}
