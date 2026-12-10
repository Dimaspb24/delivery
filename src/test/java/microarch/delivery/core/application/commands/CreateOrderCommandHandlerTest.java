package microarch.delivery.core.application.commands;

import static microarch.delivery.fixtures.DeliveryFixtures.newCompletedOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateOrderCommandHandlerTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final GeoClient geo = mock(GeoClient.class);
    private final CreateOrderCommandHandler handler = new CreateOrderCommandHandlerImpl(orders, geo);

    @Test
    void createsOrderUsingLocationFromGeo() {
        var orderId = UUID.randomUUID();

        var command = CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "10", "2", 5)
                .getValueOrThrow();
        var location = Location.mustCreate(6, 6);
        when(geo.getLocation(command.getAddress())).thenReturn(Result.success(location));

        var result = handler.handle(command);

        assertThat(result.getValueOrThrow()).isEqualTo(orderId);
        var orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orders).addIfAbsent(orderCaptor.capture());
        var order = orderCaptor.getValue();
        assertThat(order.getId()).isEqualTo(orderId);
        assertThat(order.getStatus()).isEqualTo(Order.Status.CREATED);
        assertThat(order.getVolume().getLiters()).isEqualTo(5);
        assertThat(order.getLocation()).isEqualTo(location);
    }

    @Test
    void returnsExistingOrderIdWithoutCallingGeoOrSavingAnOrder() {
        var order = newCompletedOrder();
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));
        var command = CreateOrderCommand.create(order.getId(), "Spain", "Madrid", "Calle Mayor", "10", "2", 9)
                .getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.getValueOrThrow()).isEqualTo(order.getId());
        verify(orders, never()).addIfAbsent(any());
        verifyNoInteractions(geo);
    }

    @Test
    void propagatesLocationValidationErrorWithoutSavingOrder() {
        var command = CreateOrderCommand.create(UUID.randomUUID(), "Spain", "Madrid", "Calle Mayor", "10", "2", 5)
                .getValueOrThrow();
        var error = GeneralErrors.valueIsOutOfRange("x", 11, 1, 10);
        when(geo.getLocation(command.getAddress())).thenReturn(Result.failure(error));

        var result = handler.handle(command);

        assertThat(result.getError()).isEqualTo(error);
        verify(orders, never()).addIfAbsent(any());
    }
}
