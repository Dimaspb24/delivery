package microarch.delivery.core.application.commands;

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

    @Override
    @Transactional
    public Result<Courier, Error> handle() {
        var orderResult = orders.findAnyCreated();
        if (orderResult.isEmpty()) {
            return Result.failure(Errors.noCreatedOrder());
        }

        var order = orderResult.get();
        var result = dispatchService.dispatch(order, couriers.findAll());
        if (result.isSuccess()) {
            orders.update(order);
            couriers.update(result.getValue());
        }
        return result;
    }
}
