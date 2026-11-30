package microarch.delivery.core.domain.model.courier;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import libs.ddd.BaseEntity;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.AccessLevel;
import lombok.Getter;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.order.OrderId;

@Entity
@Table(name = "assignments")
@Getter
public class Assignment extends BaseEntity<AssignmentId> {

    private static final int MAX_COMPLETION_DISTANCE = 1;

    @Column(name = "order_id", nullable = false, unique = true, updatable = false)
    private OrderId orderId;

    @Embedded
    private Volume volume;

    @Embedded
    private Location location;

    @Getter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssignmentStatus status;

    protected Assignment() {
    }

    private Assignment(OrderId orderId, Volume volume, Location location) {
        super(AssignmentId.generate());
        this.orderId = orderId;
        this.volume = volume;
        this.location = location;
        this.status = AssignmentStatus.ASSIGNED;
    }

    public static Result<Assignment, Error> create(OrderId orderId, Volume volume, Location location) {
        if (orderId == null) {
            return Result.failure(GeneralErrors.valueIsRequired("orderId"));
        }
        if (volume == null) {
            return Result.failure(GeneralErrors.valueIsRequired("volume"));
        }
        if (location == null) {
            return Result.failure(GeneralErrors.valueIsRequired("location"));
        }

        return Result.success(new Assignment(orderId, volume, location));
    }

    public boolean isCompleted() {
        return status == AssignmentStatus.COMPLETED;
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

    private enum AssignmentStatus {
        ASSIGNED,
        COMPLETED
    }
}
