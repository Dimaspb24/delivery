package microarch.delivery.core.domain.model.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.stream.Stream;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OrderTest {

    private static final UUID BASKET_ID = UUID.fromString("688d9f14-8f02-4c0d-a209-67e6eccec9d3");
    private static final Location DESTINATION = Location.mustCreate(4, 5);
    private static final Volume VOLUME = Volume.mustCreate(5);

    @Test
    void createsOrderUsingTheBasketIdAndDeliveryDetails() {
        var result = Order.create(BASKET_ID, DESTINATION, VOLUME);

        assertThat(result.isSuccess()).isTrue();
        var order = result.getValue();
        assertThat(order.getId()).isEqualTo(BASKET_ID);
        assertThat(order.getLocation()).isEqualTo(DESTINATION);
        assertThat(order.getVolume()).isEqualTo(VOLUME);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @ParameterizedTest(name = "{0} is required")
    @MethodSource("missingRequiredFields")
    void rejectsMissingRequiredFields(String field, UUID id, Location location, Volume volume) {
        var result = Order.create(id, location, volume);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired(field));
    }

    private static Stream<Arguments> missingRequiredFields() {
        return Stream.of(
                Arguments.of("id", null, DESTINATION, VOLUME),
                Arguments.of("id", new UUID(0, 0), DESTINATION, VOLUME),
                Arguments.of("location", BASKET_ID, null, VOLUME),
                Arguments.of("volume", BASKET_ID, DESTINATION, null));
    }

    @Test
    void assignsCreatedOrderThenCompletesAssignedOrder() {
        var order = createOrder();

        var assignment = order.assign();
        assertThat(assignment.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);

        var completion = order.complete();
        assertThat(completion.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void rejectsCompletingCreatedOrder() {
        var order = createOrder();

        var result = order.complete();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError().getCode()).isEqualTo("order.not.assigned");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void rejectsAssigningAlreadyAssignedOrder() {
        var order = createOrder();
        order.assign().getOrElseThrow();

        var result = order.assign();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError().getCode()).isEqualTo("order.not.created");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }

    @Test
    void keepsCompletedOrderInItsFinalStatus() {
        var order = createOrder();
        order.assign().getOrElseThrow();
        order.complete().getOrElseThrow();

        assertThat(order.assign().isFailure()).isTrue();
        assertThat(order.complete().isFailure()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void identifiesOrdersByIdRatherThanDeliveryDetails() {
        var order = createOrder();
        var sameOrder = Order.create(BASKET_ID, Location.mustCreate(1, 1), Volume.mustCreate(1)).getValueOrThrow();
        var anotherOrder = Order.create(UUID.randomUUID(), DESTINATION, VOLUME).getValueOrThrow();

        assertThat(order).isEqualTo(sameOrder).hasSameHashCodeAs(sameOrder).isNotEqualTo(anotherOrder);
    }

    private static Order createOrder() {
        return Order.create(BASKET_ID, DESTINATION, VOLUME).getValueOrThrow();
    }
}
