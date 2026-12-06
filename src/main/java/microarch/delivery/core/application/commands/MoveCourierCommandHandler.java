package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.UnitResult;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MoveCourierCommandHandler {

    private final CourierRepository couriers;

    public MoveCourierCommandHandler(CourierRepository couriers) {
        this.couriers = couriers;
    }

    @Transactional
    public UnitResult<Error> handle(MoveCourierCommand command) {
        var idError = Guard.againstNullOrEmpty(command.courierId(), "courierId");
        if (idError != null) {
            return UnitResult.failure(idError);
        }

        var found = couriers.findById(command.courierId());
        if (found.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("courier", command.courierId()));
        }

        var courier = found.get();
        var moved = courier.moveTo(command.location());
        if (moved.isSuccess()) {
            couriers.update(courier);
        }
        return moved;
    }
}
