package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Guard;
import libs.errs.Result;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateOrderCommandHandler {

    private final OrderRepository orders;

    public CreateOrderCommandHandler(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public Result<UUID, Error> handle(CreateOrderCommand command) {
        var addressError = Guard.combine(
                Guard.againstNullOrEmpty(command.country(), "country"),
                Guard.againstNullOrEmpty(command.city(), "city"),
                Guard.againstNullOrEmpty(command.street(), "street"),
                Guard.againstNullOrEmpty(command.house(), "house"));
        if (addressError != null) {
            return Result.failure(addressError);
        }

        var volume = Volume.create(command.volume());
        if (volume.isFailure()) {
            return Result.failure(volume.getError());
        }

        var created = Order.create(command.orderId(), Location.random(), volume.getValue());
        if (created.isFailure()) {
            return Result.failure(created.getError());
        }

        var order = created.getValue();
        orders.add(order);
        return Result.success(order.getId());
    }
}
