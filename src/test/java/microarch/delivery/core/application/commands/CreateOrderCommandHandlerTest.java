package microarch.delivery.core.application.commands;

import static microarch.delivery.fixtures.DeliveryFixtures.newCompletedOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateOrderCommandHandlerTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final CreateOrderCommandHandler handler = new CreateOrderCommandHandlerImpl(orders);

    @Test
    void createsOrderWithRequestedIdAndVolume() {
        var orderId = UUID.randomUUID();

        var command = CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "10", "2", 5)
                .getValueOrThrow();
        var result = handler.handle(command);

        assertThat(result.getValueOrThrow()).isEqualTo(orderId);
        var orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orders).addIfAbsent(orderCaptor.capture());
        var order = orderCaptor.getValue();
        assertThat(order.getId()).isEqualTo(orderId);
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(order.getVolume().getLiters()).isEqualTo(5);
        assertThat(order.getLocation().getX()).isBetween(1, 10);
        assertThat(order.getLocation().getY()).isBetween(1, 10);
    }

    @Test
    void returnsExistingOrderIdWithoutAddingAnOrder() {
        var order = newCompletedOrder();
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));
        var command = CreateOrderCommand.create(order.getId(), "Spain", "Madrid", "Calle Mayor", "10", "2", 9)
                .getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.getValueOrThrow()).isEqualTo(order.getId());
        verify(orders, never()).addIfAbsent(any());
    }
}
