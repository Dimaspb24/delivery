package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateOrderCommandHandlerTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final CreateOrderCommandHandler handler = new CreateOrderCommandHandler(orders);

    @Test
    void createsOrderWithRequestedIdAndVolume() {
        var orderId = UUID.randomUUID();

        var result = handler.handle(command(orderId, 5));

        assertThat(result.getValueOrThrow()).isEqualTo(orderId);
        var orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orders).add(orderCaptor.capture());
        var order = orderCaptor.getValue();
        assertThat(order.getId()).isEqualTo(orderId);
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(order.getVolume().getLiters()).isEqualTo(5);
        assertThat(order.getLocation().getX()).isBetween(1, 10);
        assertThat(order.getLocation().getY()).isBetween(1, 10);
    }

    @Test
    void rejectsNonPositiveVolumeWithoutSavingOrder() {
        var result = handler.handle(command(UUID.randomUUID(), 0));

        assertThat(result.isFailure()).isTrue();
        verifyNoInteractions(orders);
    }

    private CreateOrderCommand command(UUID orderId, int volume) {
        return new CreateOrderCommand(orderId, "Spain", "Madrid", "Calle Mayor", "10", "2", volume);
    }
}
