package microarch.delivery.core.domain.services;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.order.Order;

public final class OrderDispatchServiceImpl implements OrderDispatchService {

    @Override
    public Result<Courier, Error> dispatch(Order order, List<Courier> couriers) {
        if (order == null) {
            return Result.failure(GeneralErrors.valueIsRequired("order"));
        }
        if (couriers == null) {
            return Result.failure(GeneralErrors.valueIsRequired("couriers"));
        }
        if (order.getStatus() != Order.Status.CREATED) {
            return Result.failure(Order.Errors.notCreated());
        }
        if (couriers.stream().anyMatch(Objects::isNull)) {
            return Result.failure(GeneralErrors.valueIsInvalid("couriers", "contains null"));
        }

        var winner = couriers.stream()
                .filter(courier -> courier.canTakeOrder(order.getVolume()))
                .min(Comparator.comparingLong(courier -> courier.getLocation().distanceTo(order.getLocation())))
                .orElse(null);
        if (winner == null) {
            return Result.failure(Errors.noEligibleCourier());
        }

        var assignment = winner.assignOrder(order.getId(), order.getVolume(), order.getLocation());
        if (assignment.isFailure()) {
            return Result.failure(assignment.getError());
        }

        order.assign().getOrElseThrow();
        return Result.success(winner);
    }
}
