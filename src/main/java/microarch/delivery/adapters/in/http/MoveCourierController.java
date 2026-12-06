package microarch.delivery.adapters.in.http;

import static microarch.delivery.adapters.in.http.HttpRequestException.ensureSuccess;
import static microarch.delivery.adapters.in.http.HttpRequestException.valueOrThrow;

import java.util.UUID;
import microarch.delivery.adapters.in.http.api.MoveCourierApi;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MoveCourierController implements MoveCourierApi {

    private final MoveCourierCommandHandler handler;

    public MoveCourierController(MoveCourierCommandHandler handler) {
        this.handler = handler;
    }

    @Override
    public ResponseEntity<Void> moveCourier(UUID courierId, Location request) {
        var location = valueOrThrow(
                microarch.delivery.core.domain.model.Location.create(request.getX(), request.getY()),
                HttpStatus.BAD_REQUEST);
        var command = valueOrThrow(MoveCourierCommand.create(courierId, location), HttpStatus.BAD_REQUEST);
        ensureSuccess(handler.handle(command), HttpStatus.CONFLICT);
        return ResponseEntity.ok().build();
    }
}
