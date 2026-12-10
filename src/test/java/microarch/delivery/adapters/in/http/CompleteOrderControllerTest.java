package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import libs.errs.UnitResult;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class CompleteOrderControllerTest {

    private final CompleteOrderCommandHandler handler = mock(CompleteOrderCommandHandler.class);
    private final CompleteOrderController controller = new CompleteOrderController(handler);

    @Test
    void passesBothIdsToTheUseCaseAndReturnsAnEmptyResponse() {
        var courierId = UUID.randomUUID();
        var orderId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(UnitResult.success());

        var response = controller.completeOrder(courierId, orderId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
        var command = ArgumentCaptor.forClass(CompleteOrderCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getCourierId()).isEqualTo(courierId);
        assertThat(command.getValue().getOrderId()).isEqualTo(orderId);
    }
}
