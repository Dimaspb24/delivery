package microarch.delivery.core.domain.model.courier;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import libs.ddd.BaseEntity;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.Getter;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;

@Entity
@Table(name = "assignments", uniqueConstraints = @UniqueConstraint(columnNames = "order_id"))
@Getter
public class Assignment extends BaseEntity<UUID> {

    private static final int MAX_COMPLETION_DISTANCE = 1;

    @Column(name = "order_id")
    private UUID orderId;

    @Embedded
    private Volume volume;

    @Embedded
    private Location location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssignmentStatus status;

    protected Assignment() {
    }

    private Assignment(UUID orderId, Volume volume, Location location) {
        super(UUID.randomUUID());
        this.orderId = orderId;
        this.volume = volume;
        this.location = location;
        this.status = AssignmentStatus.ASSIGNED;
    }

    public static Result<Assignment, Error> create(UUID orderId, Volume volume, Location location) {
        var orderIdError = Guard.againstNullOrEmpty(orderId, "orderId");
        if (orderIdError != null) {
            return Result.failure(orderIdError);
        }
        if (volume == null) {
            return Result.failure(GeneralErrors.valueIsRequired("volume"));
        }
        if (location == null) {
            return Result.failure(GeneralErrors.valueIsRequired("location"));
        }

        return Result.success(new Assignment(orderId, volume, location));
    }

    public UnitResult<Error> complete(Location courierLocation) {
        if (courierLocation == null) {
            return UnitResult.failure(GeneralErrors.valueIsRequired("courierLocation"));
        }
        if (status != AssignmentStatus.ASSIGNED) {
            return UnitResult.failure(Error.of("assignment.already.completed", "The assignment is already completed."));
        }
        if (location.distanceTo(courierLocation) > MAX_COMPLETION_DISTANCE) {
            return UnitResult.failure(
                    Error.of("assignment.courier.too.far", "The courier must be at most one step from the order."));
        }

        status = AssignmentStatus.COMPLETED;
        return UnitResult.success();
    }

    public enum AssignmentStatus {
        ASSIGNED,
        COMPLETED
    }
}
