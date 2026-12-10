package microarch.delivery.core.application.commands;

import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.services.OrderDispatchServiceImpl;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

class AssignOrderCommandHandlerTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final CourierRepository couriers = mock(CourierRepository.class);
    private final AssignOrderCommandHandler handler =
            new AssignOrderCommandHandlerImpl(orders, couriers, new OrderDispatchServiceImpl(),
                    mock(DomainEventPublisher.class));

    @Test
    void returnsErrorWithoutLoadingCouriersWhenThereIsNoCreatedOrder() {
        var result = handler.handle();

        assertThat(result.getError()).isEqualTo(AssignOrderCommandHandler.Errors.noCreatedOrder());
        verifyNoInteractions(couriers);
    }

    @Test
    void leavesOrderCreatedWhenNoCourierCanAcceptIt() {
        var order = newOrder();
        when(orders.findAnyCreated()).thenReturn(Optional.of(order));
        when(couriers.findAll()).thenReturn(List.of());

        var result = handler.handle();

        assertThat(result.getError()).isEqualTo(AssignOrderCommandHandler.Errors.noEligibleCourier());
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        verify(orders, never()).update(order);
        verify(couriers, never()).update(any());
    }
}
