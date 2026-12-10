package microarch.delivery.core.application.commands;

import java.util.List;
import libs.ddd.DomainEventPublisher;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CompleteOrderCommandHandlerImpl implements CompleteOrderCommandHandler {

    private final CourierRepository couriers;
    private final OrderRepository orders;
    private final TransactionTemplate transactions;
    private final DomainEventPublisher events;

    public CompleteOrderCommandHandlerImpl(CourierRepository couriers, OrderRepository orders,
            TransactionTemplate transactions, DomainEventPublisher events) {
        this.couriers = couriers;
        this.orders = orders;
        this.transactions = transactions;
        this.events = events;
    }

    @Override
    public UnitResult<Error> handle(CompleteOrderCommand command) {
        return transactions.execute(transaction -> {
            var foundCourier = couriers.findByIdForUpdate(command.getCourierId());
            if (foundCourier.isEmpty()) {
                return UnitResult.failure(GeneralErrors.notFound("courier", command.getCourierId()));
            }

            var foundOrder = orders.findById(command.getOrderId());
            if (foundOrder.isEmpty()) {
                return UnitResult.failure(GeneralErrors.notFound("order", command.getOrderId()));
            }

            var courier = foundCourier.get();
            var order = foundOrder.get();
            var assignmentCompleted = courier.completeAssignment(order.getId());
            if (assignmentCompleted.isFailure()) {
                return assignmentCompleted;
            }

            var orderCompleted = order.complete();
            if (orderCompleted.isFailure()) {
                transaction.setRollbackOnly();
                return orderCompleted;
            }

            couriers.update(courier);
            orders.update(order);
            events.publish(List.of(order));
            return UnitResult.success();
        });
    }
}
