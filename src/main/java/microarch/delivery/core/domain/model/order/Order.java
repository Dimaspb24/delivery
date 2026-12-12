package microarch.delivery.core.domain.model.order;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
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
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;

@Entity
@Table(name = "orders")
@Getter
public class Order extends Aggregate<UUID> {

    @Version
    @Getter(AccessLevel.NONE)
    private Long version;

    @Embedded
    private Location location;

    @Embedded
    private Volume volume;

    @Enumerated(EnumType.STRING)
    private Status status;

    protected Order() {
    }

    private Order(UUID id, Location location, Volume volume) {
        super(id);
        this.location = location;
        this.volume = volume;
        this.status = Status.CREATED;
    }

    public static Result<Order, Error> create(UUID id, Location location, Volume volume) {
        var idError = Guard.againstNullOrEmpty(id, "id");
        if (idError != null) {
            return Result.failure(idError);
        }
        if (location == null) {
            return Result.failure(GeneralErrors.valueIsRequired("location"));
        }
        if (volume == null) {
            return Result.failure(GeneralErrors.valueIsRequired("volume"));
        }

        return Result.success(new Order(id, location, volume));
    }

    public UnitResult<Error> assign() {
        if (status != Status.CREATED) {
            return UnitResult.failure(Errors.notCreated());
        }

        status = Status.ASSIGNED;
        raiseDomainEvent(new OrderAssignedDomainEvent(getId()));
        return UnitResult.success();
    }

    public UnitResult<Error> complete() {
        if (status != Status.ASSIGNED) {
            return UnitResult.failure(Errors.notAssigned());
        }

        status = Status.COMPLETED;
        raiseDomainEvent(new OrderCompletedDomainEvent(getId()));
        return UnitResult.success();
    }

    public enum Status {
        CREATED,
        ASSIGNED,
        COMPLETED
    }

    public static final class Errors {

        private Errors() {
        }

        public static Error notCreated() {
            return Error.of("order.not.created", "Only a created order can be assigned.");
        }

        public static Error notAssigned() {
            return Error.of("order.not.assigned", "Only an assigned order can be completed.");
        }
    }
}
