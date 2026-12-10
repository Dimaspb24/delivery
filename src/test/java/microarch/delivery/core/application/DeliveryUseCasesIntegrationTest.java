package microarch.delivery.core.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import libs.ddd.DomainEvent;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.adapters.out.postgres.outbox.PublishOrderOutboxJob;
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
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.DomainEventProducer;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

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
    private DomainEventProducer orderEvents;
    @Autowired
    private PublishOrderOutboxJob publishOutbox;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void deliversOrderAndRemovesItFromOpenOrders() {
        var orderId = UUID.randomUUID();
        var orderCommand = CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "10", "2", 5)
                .getValueOrThrow();
        createOrder.handle(orderCommand).getValueOrThrow();
        verifyNoInteractions(orderEvents);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox", Long.class)).isZero();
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
        record StoredEvent(UUID id, String type, UUID payloadEventId, UUID payloadOrderId, Instant occurredOnUtc) {
        }
        var events = jdbc.query("""
                SELECT id, event_type, occurred_on_utc, payload::jsonb ->> 'eventId' AS payload_event_id,
                       payload::jsonb ->> 'orderId' AS payload_order_id
                FROM outbox
                WHERE aggregate_type = 'Order' AND aggregate_id = ?
                ORDER BY occurred_on_utc, id
                """, (row, index) -> new StoredEvent(row.getObject("id", UUID.class), row.getString("event_type"),
                UUID.fromString(row.getString("payload_event_id")), UUID.fromString(row.getString("payload_order_id")),
                row.getObject("occurred_on_utc", OffsetDateTime.class).toInstant()),
                orderId);
        assertThat(events).extracting(StoredEvent::type)
                .containsExactly(OrderAssignedDomainEvent.class.getName(), OrderCompletedDomainEvent.class.getName());
        assertThat(events).allSatisfy(event -> {
            assertThat(event.payloadEventId()).isEqualTo(event.id());
            assertThat(event.payloadOrderId()).isEqualTo(orderId);
        });
        var assigned = events.getFirst().id();
        var completed = events.getLast().id();
        assertThat(countPendingEvents()).isEqualTo(2);
        verifyNoInteractions(orderEvents);

        ArgumentMatcher<DomainEvent> completedEvent = event -> event instanceof OrderCompletedDomainEvent completion
                && completion.getEventId().equals(completed) && completion.getOrderId().equals(orderId)
                && Duration.between(events.getLast().occurredOnUtc(), completion.getOccurredOnUtc()).abs().toNanos()
                        <= 1_000;
        doThrow(new IllegalStateException("Kafka unavailable")).doNothing().when(orderEvents)
                .produce(argThat(completedEvent));
        publishOutbox.run();
        verify(orderEvents).produce(argThat(event -> event instanceof OrderAssignedDomainEvent orderAssigned
                        && orderAssigned.getEventId().equals(assigned) && orderAssigned.getOrderId().equals(orderId)));
        assertThat(countPendingEvents()).isEqualTo(1);
        publishOutbox.run();
        assertThat(countPendingEvents()).isEqualTo(1);
        verify(orderEvents).produce(argThat(completedEvent));
        clearInvocations(orderEvents);

        publishOutbox.run();
        publishOutbox.run();

        var published = inOrder(orderEvents);
        published.verify(orderEvents).produce(argThat(completedEvent));
        published.verifyNoMoreInteractions();
        assertThat(countPendingEvents()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox WHERE processed_on_utc IS NOT NULL", Long.class))
                .isEqualTo(2);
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

    private long countPendingEvents() {
        return jdbc.queryForObject("SELECT count(*) FROM outbox WHERE processed_on_utc IS NULL", Long.class);
    }
}
