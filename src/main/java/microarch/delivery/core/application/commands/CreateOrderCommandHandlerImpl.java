package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {

    private final OrderRepository orders;

    public CreateOrderCommandHandlerImpl(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    @Transactional
    public Result<UUID, Error> handle(CreateOrderCommand command) {
        var existing = orders.findById(command.getOrderId());
        if (existing.isPresent()) {
            return Result.success(existing.get().getId());
        }

        var created = Order.create(command.getOrderId(), Location.random(), command.getVolume());
        if (created.isFailure()) {
            return Result.failure(created.getError());
        }

        var order = created.getValue();
        orders.addIfAbsent(order);
        return Result.success(order.getId());
    }
}
