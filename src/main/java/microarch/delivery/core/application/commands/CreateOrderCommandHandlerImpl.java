package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Result;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {

    private final OrderRepository orders;
    private final GeoClient geo;

    @Override
    public Result<UUID, Error> handle(CreateOrderCommand command) {
        var existing = orders.findById(command.getOrderId());
        if (existing.isPresent()) {
            return Result.success(existing.get().getId());
        }

        var location = geo.getLocation(command.getAddress());
        if (location.isFailure()) {
            return Result.failure(location.getError());
        }

        var created = Order.create(command.getOrderId(), location.getValue(), command.getVolume());
        if (created.isFailure()) {
            return Result.failure(created.getError());
        }

        var order = created.getValue();
        orders.addIfAbsent(order);
        return Result.success(order.getId());
    }
}
