package microarch.delivery.core.application;

import static microarch.delivery.fixtures.DeliveryFixtures.newCourier;
import static microarch.delivery.fixtures.DeliveryFixtures.newCourierWithAssignment;
import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderEventPublisher;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class AssignOrderCommandHandlerIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CourierRepository courierRepository;

    @Autowired
    private AssignOrderCommandHandler dispatch;
    @Autowired
    private OrderEventPublisher orderEvents;

    @Test
    void dispatchCommitsOrderAndCourierTogether() {
        var order = newOrder();
        var courier = newCourier();
        orderRepository.add(order);
        courierRepository.add(courier);

        var winner = dispatch.handle().getValueOrThrow();

        assertThat(winner.getId()).isEqualTo(courier.getId());
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(courierRepository.findById(courier.getId()).orElseThrow().getAssignments())
                .singleElement().satisfies(assignment -> assertThat(assignment.getOrderId()).isEqualTo(order.getId()));
    }

    @Test
    void dispatchRollsBackBothAggregatesWhenTheAssignmentCannotBeStored() {
        var order = newOrder();
        var existing = newCourierWithAssignment(order.getId(), Volume.mustCreate(20));
        var available = newCourier();
        orderRepository.add(order);
        courierRepository.add(existing);
        courierRepository.add(available);

        assertThatThrownBy(dispatch::handle).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(orderRepository.findAnyCreated().map(Order::getId)).contains(order.getId());
        assertThat(courierRepository.findById(available.getId()).orElseThrow().getAssignments()).isEmpty();
        assertThat(courierRepository.findById(existing.getId()).orElseThrow().getAssignments()).hasSize(1);
        verifyNoInteractions(orderEvents);
    }
}
