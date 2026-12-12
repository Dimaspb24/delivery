package microarch.delivery.core.application.commands;

import java.util.List;
import libs.ddd.DomainEventPublisher;
import libs.errs.Error;
import libs.errs.Result;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.services.OrderDispatchService;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssignOrderCommandHandlerImpl implements AssignOrderCommandHandler {

    private final OrderRepository orders;
    private final CourierRepository couriers;
    private final OrderDispatchService dispatchService;
    private final DomainEventPublisher events;

    @Override
    @Transactional
    public Result<Courier, Error> handle() {
        var orderResult = orders.findAnyCreated();
        if (orderResult.isEmpty()) {
            return Result.failure(Errors.noCreatedOrder());
        }

        var order = orderResult.get();
        return dispatchService.dispatch(order, couriers.findAll())
                .onSuccess(courier -> {
                    orders.update(order);
                    couriers.update(courier);
                    events.publish(List.of(order));
                })
                .mapError(error -> error.getCode().equals(OrderDispatchService.Errors.noEligibleCourier().getCode())
                        ? Errors.noEligibleCourier()
                        : error);
    }
}
