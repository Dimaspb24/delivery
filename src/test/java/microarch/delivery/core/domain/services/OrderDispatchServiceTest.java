package microarch.delivery.core.domain.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.order.Order;
import org.junit.jupiter.api.Test;

class OrderDispatchServiceTest {

    private static final UUID ORDER_ID = UUID.fromString("688d9f14-8f02-4c0d-a209-67e6eccec9d3");
    private static final UUID OTHER_ORDER_ID = UUID.fromString("683fd648-dd5d-4405-a288-39b83bedfbff");
    private static final Location DESTINATION = Location.mustCreate(2, 3);

    private final OrderDispatchService service = new OrderDispatchServiceImpl();

    @Test
    void assignsToTheClosestCourierAndUpdatesBothAggregates() {
        var order = createOrder(5);
        var far = createCourier("Петя", 9, 5);
        var nearest = createCourier("Маша", 4, 5);
        var farther = createCourier("Вера", 2, 10);

        var result = service.dispatch(order, List.of(far, nearest, farther));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isSameAs(nearest);
        assertThat(order.getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(nearest.getAssignments()).singleElement().satisfies(assignment -> {
            assertThat(assignment.getOrderId()).isEqualTo(order.getId());
            assertThat(assignment.getLocation()).isEqualTo(order.getLocation());
            assertThat(assignment.getVolume()).isEqualTo(order.getVolume());
            assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
        });
        assertThat(far.getAssignments()).isEmpty();
        assertThat(farther.getAssignments()).isEmpty();
    }

    @Test
    void usesDistanceAlongTheGridFromTheCurrentLocation() {
        var order = createOrder(5);
        var diagonal = createCourier("По диагонали", 4, 5);
        var alongColumn = createCourier("По вертикали", 2, 7);
        alongColumn.moveTo(Location.mustCreate(2, 6)).getOrElseThrow();

        var result = service.dispatch(order, List.of(diagonal, alongColumn));

        assertThat(result.getValue()).isSameAs(alongColumn);
        assertThat(diagonal.getAssignments()).isEmpty();
    }

    @Test
    void skipsCourierWithoutEnoughSpaceAndAcceptsAnExactFit() {
        var order = createOrder(5);
        var nearest = createCourier("Маша", 2, 3);
        var next = createCourier("Петя", 3, 3);
        reserveCapacity(nearest, 16);
        reserveCapacity(next, 15);

        var result = service.dispatch(order, List.of(nearest, next));

        assertThat(result.getValue()).isSameAs(next);
        assertThat(nearest.getAssignments()).hasSize(1);
        assertThat(next.getAssignments()).hasSize(2);
        assertThat(next.canTakeOrder(Volume.mustCreate(1))).isFalse();
        assertThat(order.getStatus()).isEqualTo(Order.Status.ASSIGNED);
    }

    @Test
    void picksFirstCourierInInputOrderWhenDistancesAreEqual() {
        var order = createOrder(5);
        var first = createCourier("Первый", 1, 3);
        var second = createCourier("Второй", 2, 4);

        var result = service.dispatch(order, List.of(first, second));

        assertThat(result.getValue()).isSameAs(first);
        assertThat(second.getAssignments()).isEmpty();
    }

    @Test
    void returnsBusinessErrorWhenThereAreNoCouriers() {
        var order = createOrder(5);

        var result = service.dispatch(order, List.of());

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(OrderDispatchService.Errors.noEligibleCourier());
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
    }

    @Test
    void returnsBusinessErrorWhenNoCourierHasEnoughCapacity() {
        var order = createOrder(5);
        var first = createCourier("Маша", 2, 3);
        var second = createCourier("Петя", 3, 3);
        reserveCapacity(first, 20);
        reserveCapacity(second, 16);

        var result = service.dispatch(order, List.of(first, second));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(OrderDispatchService.Errors.noEligibleCourier());
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(first.getAssignments()).hasSize(1);
        assertThat(second.getAssignments()).hasSize(1);
    }

    @Test
    void onlyDispatchesAnOrderOnce() {
        var order = createOrder(5);
        var first = createCourier("Маша", 2, 3);
        var second = createCourier("Петя", 3, 3);
        service.dispatch(order, List.of(first)).getValueOrThrow();

        var result = service.dispatch(order, List.of(second));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.notCreated());
        assertThat(order.getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(first.getAssignments()).hasSize(1);
        assertThat(second.getAssignments()).isEmpty();
    }

    @Test
    void rejectsDispatchingCompletedOrder() {
        var order = createOrder(5);
        order.assign().getOrElseThrow();
        order.complete().getOrElseThrow();
        var courier = createCourier("Маша", 2, 3);

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.notCreated());
        assertThat(order.getStatus()).isEqualTo(Order.Status.COMPLETED);
        assertThat(courier.getAssignments()).isEmpty();
    }

    @Test
    void propagatesTheAssignmentErrorWithoutChangingTheOrder() {
        var order = createOrder(5);
        var courier = createCourier("Маша", 2, 3);
        courier.assignOrder(order.getId(), order.getVolume(), order.getLocation()).getOrElseThrow();

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.orderAlreadyAssigned());
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @Test
    void rejectsMissingOrderOrCourierList() {
        var order = createOrder(5);

        assertThat(service.dispatch(null, List.of()).getError()).isEqualTo(GeneralErrors.valueIsRequired("order"));
        assertThat(service.dispatch(order, null).getError()).isEqualTo(GeneralErrors.valueIsRequired("couriers"));
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
    }

    @Test
    void rejectsMissingCourierInTheListWithoutAssigningTheOrder() {
        var order = createOrder(5);
        var courier = createCourier("Маша", 2, 3);

        var result = service.dispatch(order, Arrays.asList(courier, null));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsInvalid("couriers", "contains null"));
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(courier.getAssignments()).isEmpty();
    }

    private static Order createOrder(int liters) {
        return Order.create(ORDER_ID, DESTINATION, Volume.mustCreate(liters)).getValueOrThrow();
    }

    private static Courier createCourier(String name, int x, int y) {
        return Courier.create(name, Location.mustCreate(x, y)).getValueOrThrow();
    }

    private static void reserveCapacity(Courier courier, int liters) {
        courier.assignOrder(OTHER_ORDER_ID, Volume.mustCreate(liters), DESTINATION).getOrElseThrow();
    }
}
