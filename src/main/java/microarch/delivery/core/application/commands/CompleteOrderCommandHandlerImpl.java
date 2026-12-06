package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompleteOrderCommandHandlerImpl implements CompleteOrderCommandHandler {

    private final CourierRepository couriers;
    private final OrderRepository orders;

    public CompleteOrderCommandHandlerImpl(CourierRepository couriers, OrderRepository orders) {
        this.couriers = couriers;
        this.orders = orders;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(CompleteOrderCommand command) {
        var foundCourier = couriers.findByIdForUpdate(command.getCourierId());
        if (foundCourier.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("courier", command.getCourierId()));
        }

        var foundOrder = orders.findById(command.getOrderId());
        if (foundOrder.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("order", command.getOrderId()));
        }

        var order = foundOrder.get();
        var courier = foundCourier.get();
        var completed = order.completeAfterAssignment(() -> courier.completeAssignment(order.getId()));
        if (completed.isSuccess()) {
            couriers.update(courier);
            orders.update(order);
        }
        return completed;
    }
}
