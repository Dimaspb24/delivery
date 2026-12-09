package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateCourierCommandHandlerImpl implements CreateCourierCommandHandler {

    private final CourierRepository couriers;

    public CreateCourierCommandHandlerImpl(CourierRepository couriers) {
        this.couriers = couriers;
    }

    @Override
    @Transactional
    public Result<UUID, Error> handle(CreateCourierCommand command) {
        var created = Courier.create(command.getName(), Location.mustCreate(1, 1));
        if (created.isFailure()) {
            return Result.failure(created.getError());
        }

        var courier = created.getValue();
        couriers.add(courier);
        return Result.success(courier.getId());
    }
}
