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
public class CreateCourierCommandHandler {

    private final CourierRepository couriers;

    public CreateCourierCommandHandler(CourierRepository couriers) {
        this.couriers = couriers;
    }

    @Transactional
    public Result<UUID, Error> handle(CreateCourierCommand command) {
        var created = Courier.create(command.name(), Location.mustCreate(1, 1));
        if (created.isFailure()) {
            return Result.failure(created.getError());
        }

        var courier = created.getValue();
        couriers.add(courier);
        return Result.success(courier.getId());
    }
}
