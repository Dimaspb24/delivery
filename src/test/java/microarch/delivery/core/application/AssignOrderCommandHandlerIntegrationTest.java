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
import microarch.delivery.core.ports.DomainEventProducer;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

class AssignOrderCommandHandlerIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CourierRepository courierRepository;

    @Autowired
    private AssignOrderCommandHandler dispatch;
    @Autowired
    private DomainEventProducer orderEvents;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate transactions;

    @Test
    void rollsBackTheOutboxEntryWithTheOrderEvenAfterSuccessfulDispatch() {
        var order = newOrder();
        orderRepository.add(order);
        courierRepository.add(newCourier());

        transactions.executeWithoutResult(transaction -> {
            assertThat(dispatch.handle().isSuccess()).isTrue();
            transaction.setRollbackOnly();
        });

        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox", Long.class)).isZero();
    }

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
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox", Long.class)).isZero();
    }
}
