package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Guard;
import libs.errs.Result;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.Location;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class MoveCourierCommand {

    private final UUID courierId;
    private final Location location;

    public static Result<MoveCourierCommand, Error> create(UUID courierId, int x, int y) {
        return Location.create(x, y).flatMap(location -> {
            var error = Guard.againstNullOrEmpty(courierId, "courierId");
            if (error != null) {
                return Result.failure(error);
            }
            return Result.success(new MoveCourierCommand(courierId, location));
        });
    }
}
