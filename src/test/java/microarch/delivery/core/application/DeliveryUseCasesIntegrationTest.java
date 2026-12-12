package microarch.delivery.core.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.UUID;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderEventPublisher;
import microarch.delivery.core.ports.OrderIntegrationEvent;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class DeliveryUseCasesIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private CreateOrderCommandHandler createOrder;
    @Autowired
    private CreateCourierCommandHandler createCourier;
    @Autowired
    private MoveCourierCommandHandler moveCourier;
    @Autowired
    private AssignOrderCommandHandler assignOrder;
    @Autowired
    private CompleteOrderCommandHandler completeOrder;
    @Autowired
    private GetAllCouriersQueryHandler getCouriers;
    @Autowired
    private GetNotCompletedOrdersQueryHandler getOrders;
    @Autowired
    private CourierRepository couriers;
    @Autowired
    private OrderRepository orders;
    @Autowired
    private OrderEventPublisher orderEvents;

    @Test
    void deliversOrderAndRemovesItFromOpenOrders() {
        var orderId = UUID.randomUUID();
        var orderCommand = CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "10", "2", 5)
                .getValueOrThrow();
        createOrder.handle(orderCommand).getValueOrThrow();
        verifyNoInteractions(orderEvents);
        var courierId = createCourier.handle(CreateCourierCommand.create("Alex").getValueOrThrow()).getValueOrThrow();
        assertThat(getCouriers.handle()).containsExactly(new CourierDto(courierId, "Alex", new LocationDto(1, 1)));

        var openOrders = getOrders.handle();
        assertThat(openOrders).singleElement().satisfies(order -> assertThat(order.id()).isEqualTo(orderId));
        var destination = openOrders.getFirst().location();

        assertThat(assignOrder.handle().getValueOrThrow().getId()).isEqualTo(courierId);
        assertThat(getOrders.handle()).isEqualTo(openOrders);

        for (int x = 2; x <= destination.x(); x++) {
            moveTo(courierId, Location.mustCreate(x, 1));
        }
        for (int y = 2; y <= destination.y(); y++) {
            moveTo(courierId, Location.mustCreate(destination.x(), y));
        }
        int adjacentX = destination.x() == 1 ? 2 : destination.x() - 1;
        var adjacent = Location.mustCreate(adjacentX, destination.y());
        moveTo(courierId, adjacent);
        assertThat(getCouriers.handle()).containsExactly(
                new CourierDto(courierId, "Alex", new LocationDto(adjacentX, destination.y())));

        completeOrder.handle(CompleteOrderCommand.create(courierId, orderId).getValueOrThrow()).getOrElseThrow();

        assertThat(getOrders.handle()).isEmpty();
        assertThat(orders.findById(orderId).orElseThrow().getStatus()).isEqualTo(Order.Status.COMPLETED);
        assertThat(couriers.findById(courierId).orElseThrow().getAssignments()).singleElement()
                .satisfies(assignment -> assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED));
        var published = inOrder(orderEvents);
        published.verify(orderEvents).publish(new OrderIntegrationEvent(orderId, OrderIntegrationEvent.Type.ASSIGNED));
        published.verify(orderEvents).publish(new OrderIntegrationEvent(orderId, OrderIntegrationEvent.Type.COMPLETED));
        published.verifyNoMoreInteractions();
    }

    @Test
    void repeatedCreateOrderReturnsExistingIdAndKeepsOriginalOrder() {
        var orderId = UUID.randomUUID();
        var original = CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "10", "2", 5)
                .getValueOrThrow();
        createOrder.handle(original).getValueOrThrow();
        var saved = orders.findById(orderId).orElseThrow();

        var repeated = CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "11", "2", 9)
                .getValueOrThrow();
        var result = createOrder.handle(repeated);

        assertThat(result.getValueOrThrow()).isEqualTo(orderId);
        assertThat(getOrders.handle()).hasSize(1);
        var restored = orders.findById(orderId).orElseThrow();
        assertThat(restored.getLocation()).isEqualTo(saved.getLocation());
        assertThat(restored.getVolume()).isEqualTo(saved.getVolume());
    }

    private void moveTo(UUID courierId, Location location) {
        var command = MoveCourierCommand.create(courierId, location.getX(), location.getY()).getValueOrThrow();
        moveCourier.handle(command).getOrElseThrow();
    }
}
