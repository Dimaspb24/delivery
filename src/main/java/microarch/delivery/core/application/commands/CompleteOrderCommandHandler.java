package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompleteOrderCommandHandler {

    private final CourierRepository couriers;
    private final OrderRepository orders;

    public CompleteOrderCommandHandler(CourierRepository couriers, OrderRepository orders) {
        this.couriers = couriers;
        this.orders = orders;
    }

    @Transactional
    public UnitResult<Error> handle(CompleteOrderCommand command) {
        var idError = Guard.combine(
                Guard.againstNullOrEmpty(command.courierId(), "courierId"),
                Guard.againstNullOrEmpty(command.orderId(), "orderId"));
        if (idError != null) {
            return UnitResult.failure(idError);
        }

        var foundCourier = couriers.findByIdForUpdate(command.courierId());
        if (foundCourier.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("courier", command.courierId()));
        }

        var foundOrder = orders.findById(command.orderId());
        if (foundOrder.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("order", command.orderId()));
        }

        var order = foundOrder.get();
        if (order.getStatus() != Order.Status.ASSIGNED) {
            return UnitResult.failure(Order.Errors.notAssigned());
        }

        var courier = foundCourier.get();
        var completed = courier.completeAssignment(order.getId());
        if (completed.isFailure()) {
            return completed;
        }

        order.complete().getOrElseThrow();
        couriers.update(courier);
        orders.update(order);
        return UnitResult.success();
    }
}
