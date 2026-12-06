package microarch.delivery.adapters.in.http;

import static microarch.delivery.adapters.in.http.HttpRequestException.ensureSuccess;
import static microarch.delivery.adapters.in.http.HttpRequestException.valueOrThrow;

import java.util.UUID;
import microarch.delivery.adapters.in.http.api.CompleteOrderApi;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CompleteOrderController implements CompleteOrderApi {

    private final CompleteOrderCommandHandler handler;

    public CompleteOrderController(CompleteOrderCommandHandler handler) {
        this.handler = handler;
    }

    @Override
    public ResponseEntity<Void> completeOrder(UUID courierId, UUID orderId) {
        var command = valueOrThrow(CompleteOrderCommand.create(courierId, orderId), HttpStatus.BAD_REQUEST);
        ensureSuccess(handler.handle(command), HttpStatus.CONFLICT);
        return ResponseEntity.ok().build();
    }
}
