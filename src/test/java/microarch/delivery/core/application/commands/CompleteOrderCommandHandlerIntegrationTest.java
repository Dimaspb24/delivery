package microarch.delivery.core.application.commands;

import static microarch.delivery.fixtures.DeliveryFixtures.newCourierWithAssignment;
import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CompleteOrderCommandHandlerIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private CompleteOrderCommandHandler handler;

    @Autowired
    private CourierRepository couriers;

    @Autowired
    private OrderRepository orders;

    @Test
    void rollsBackAssignmentWhenOrderCannotBeCompleted() {
        var order = newOrder();
        var courier = newCourierWithAssignment(order.getId(), order.getVolume());
        orders.add(order);
        couriers.add(courier);
        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.getError()).isEqualTo(Order.Errors.notAssigned());
        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(couriers.findById(courier.getId()).orElseThrow().getAssignments()).singleElement()
                .satisfies(assignment -> assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED));
    }
}
