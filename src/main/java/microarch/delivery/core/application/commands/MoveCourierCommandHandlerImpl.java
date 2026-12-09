package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MoveCourierCommandHandlerImpl implements MoveCourierCommandHandler {

    private final CourierRepository couriers;

    public MoveCourierCommandHandlerImpl(CourierRepository couriers) {
        this.couriers = couriers;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(MoveCourierCommand command) {
        var found = couriers.findById(command.getCourierId());
        if (found.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("courier", command.getCourierId()));
        }

        var courier = found.get();
        var moved = courier.moveTo(command.getLocation());
        if (moved.isSuccess()) {
            couriers.update(courier);
        }
        return moved;
    }
}
