package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

class CompleteOrderCommandHandlerTest {

    private final CourierRepository couriers = mock(CourierRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final SimpleTransactionStatus transaction = new SimpleTransactionStatus();
    private final DomainEventPublisher events = mock(DomainEventPublisher.class);
    private final CompleteOrderCommandHandler handler =
            new CompleteOrderCommandHandlerImpl(couriers, orders, new TransactionTemplate(transactionManager), events);

    @BeforeEach
    void prepareTransaction() {
        when(transactionManager.getTransaction(any())).thenReturn(transaction);
    }

    @Test
    void completesAssignmentAndOrderWhenCourierIsWithinOneStep() {
        var courier = Courier.create("Alex", Location.mustCreate(1, 1)).getValueOrThrow();
        var order = Order.create(UUID.randomUUID(), Location.mustCreate(2, 1), Volume.mustCreate(5)).getValueOrThrow();
        courier.assignOrder(order.getId(), order.getVolume(), order.getLocation()).getOrElseThrow();
        order.assign().getOrElseThrow();
        when(couriers.findByIdForUpdate(courier.getId())).thenReturn(Optional.of(courier));
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));
        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(Order.Status.COMPLETED);
        assertThat(courier.getAssignments()).singleElement()
                .satisfies(assignment -> assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED));
        verify(couriers).update(courier);
        verify(orders).update(order);
        verify(events).publish(List.of(order));
    }

    @Test
    void leavesOrderAndAssignmentUnchangedWhenCourierIsTooFar() {
        var courier = Courier.create("Alex", Location.mustCreate(1, 1)).getValueOrThrow();
        var order = Order.create(UUID.randomUUID(), Location.mustCreate(2, 2), Volume.mustCreate(5)).getValueOrThrow();
        courier.assignOrder(order.getId(), order.getVolume(), order.getLocation()).getOrElseThrow();
        order.assign().getOrElseThrow();
        when(couriers.findByIdForUpdate(courier.getId())).thenReturn(Optional.of(courier));
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));

        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValueOrThrow();
        var result = handler.handle(command);

        assertThat(result.isFailure()).isTrue();
        assertThat(order.getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(courier.getAssignments()).singleElement()
                .satisfies(assignment -> assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED));
        verify(couriers).findByIdForUpdate(courier.getId());
        verify(orders).findById(order.getId());
        verifyNoMoreInteractions(couriers, orders);
    }

    @Test
    void marksTransactionForRollbackWhenOrderCompletionFails() {
        var location = Location.mustCreate(1, 1);
        var courier = Courier.create("Alex", location).getValueOrThrow();
        var order = Order.create(UUID.randomUUID(), location, Volume.mustCreate(5)).getValueOrThrow();
        courier.assignOrder(order.getId(), order.getVolume(), order.getLocation()).getOrElseThrow();
        when(couriers.findByIdForUpdate(courier.getId())).thenReturn(Optional.of(courier));
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));

        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValueOrThrow();
        var result = handler.handle(command);

        assertThat(result.getError()).isEqualTo(Order.Errors.notAssigned());
        assertThat(transaction.isRollbackOnly()).isTrue();
        verify(couriers).findByIdForUpdate(courier.getId());
        verify(orders).findById(order.getId());
        verifyNoMoreInteractions(couriers, orders);
    }
}
