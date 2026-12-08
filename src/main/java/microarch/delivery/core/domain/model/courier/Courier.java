package microarch.delivery.core.domain.model.courier;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import libs.ddd.Aggregate;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.AccessLevel;
import lombok.Getter;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;

@Entity
@Table(name = "couriers")
@Getter
public class Courier extends Aggregate<UUID> {

    private static final Volume MAX_VOLUME = Volume.mustCreate(20);
    private static final int MAX_MOVE_DISTANCE = 1;

    @Version
    @Getter(AccessLevel.NONE)
    private Long version;

    private String name;

    @Embedded
    private Location location;

    @Embedded
    @AttributeOverride(name = "liters", column = @Column(name = "max_volume"))
    private Volume maxVolume;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "courier_id")
    private List<Assignment> assignments = new ArrayList<>();

    protected Courier() {
    }

    private Courier(String name, Location location) {
        super(UUID.randomUUID());
        this.name = name;
        this.location = location;
        this.maxVolume = MAX_VOLUME;
    }

    public static Result<Courier, Error> create(String name, Location location) {
        var nameError = Guard.againstNullOrEmpty(name, "name");
        if (nameError != null) {
            return Result.failure(nameError);
        }
        if (location == null) {
            return Result.failure(GeneralErrors.valueIsRequired("location"));
        }

        return Result.success(new Courier(name, location));
    }

    public List<Assignment> getAssignments() {
        return List.copyOf(assignments);
    }

    public boolean canTakeOrder(Volume volume) {
        if (volume == null) {
            return false;
        }

        long occupiedLiters = assignments.stream()
                .filter(assignment -> assignment.getStatus() == AssignmentStatus.ASSIGNED)
                .mapToLong(assignment -> assignment.getVolume().getLiters())
                .sum();
        return occupiedLiters + volume.getLiters() <= maxVolume.getLiters();
    }

    public UnitResult<Error> assignOrder(UUID orderId, Volume volume, Location orderLocation) {
        var candidate = Assignment.create(orderId, volume, orderLocation);
        if (candidate.isFailure()) {
            return UnitResult.failure(candidate.getError());
        }
        if (findAssignment(orderId) != null) {
            return UnitResult.failure(Errors.orderAlreadyAssigned());
        }
        if (!canTakeOrder(volume)) {
            return UnitResult.failure(Errors.capacityExceeded());
        }

        assignments.add(candidate.getValue());
        return UnitResult.success();
    }

    public UnitResult<Error> completeAssignment(UUID orderId) {
        var idError = Guard.againstNullOrEmpty(orderId, "orderId");
        if (idError != null) {
            return UnitResult.failure(idError);
        }

        var assignment = findAssignment(orderId);
        if (assignment == null) {
            return UnitResult.failure(Errors.assignmentNotFound(orderId));
        }

        return assignment.complete(location);
    }

    public UnitResult<Error> moveTo(Location destination) {
        if (destination == null) {
            return UnitResult.failure(GeneralErrors.valueIsRequired("destination"));
        }
        if (location.distanceTo(destination) > MAX_MOVE_DISTANCE) {
            return UnitResult.failure(Errors.moveTooFar());
        }

        location = destination;
        return UnitResult.success();
    }

    private Assignment findAssignment(UUID orderId) {
        return assignments.stream()
                .filter(assignment -> orderId.equals(assignment.getOrderId()))
                .findFirst()
                .orElse(null);
    }

    public static final class Errors {

        private Errors() {
        }

        public static Error orderAlreadyAssigned() {
            return Error.of("courier.order.already.assigned", "The order already has an assignment.");
        }

        public static Error capacityExceeded() {
            return Error.of("courier.capacity.exceeded", "The order exceeds the courier's capacity.");
        }

        public static Error assignmentNotFound(UUID orderId) {
            return GeneralErrors.notFound("assignment for order", orderId);
        }

        public static Error moveTooFar() {
            return Error.of("courier.move.too.far", "The courier can move at most one step.");
        }
    }
}
