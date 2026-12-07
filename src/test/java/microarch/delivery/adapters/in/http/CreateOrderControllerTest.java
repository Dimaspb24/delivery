package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.Address;
import microarch.delivery.adapters.in.http.model.CreateOrderResponse;
import microarch.delivery.adapters.in.http.model.NewOrder;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class CreateOrderControllerTest {

    private final CreateOrderCommandHandler handler = mock(CreateOrderCommandHandler.class);
    private final CreateOrderController controller = new CreateOrderController(handler);

    @Test
    void passesTheRequestDataToTheUseCaseAndReturnsTheOrderId() {
        var orderId = UUID.randomUUID();
        var address = new Address("RU", "Moscow", "Lesnaya", "1", "2");
        when(handler.handle(any())).thenReturn(Result.success(orderId));

        var response = controller.createOrder(new NewOrder(orderId, address, 0));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new CreateOrderResponse(orderId));
        var command = ArgumentCaptor.forClass(CreateOrderCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(command.getValue().getAddress().getCity()).isEqualTo("Moscow");
        assertThat(command.getValue().getVolume().getLiters()).isZero();
    }
}
