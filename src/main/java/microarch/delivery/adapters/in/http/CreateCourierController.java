package microarch.delivery.adapters.in.http;

import static microarch.delivery.adapters.in.http.HttpRequestException.valueOrThrow;

import microarch.delivery.adapters.in.http.api.CreateCourierApi;
import microarch.delivery.adapters.in.http.model.CreateCourierResponse;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CreateCourierController implements CreateCourierApi {

    private final CreateCourierCommandHandler handler;

    public CreateCourierController(CreateCourierCommandHandler handler) {
        this.handler = handler;
    }

    @Override
    public ResponseEntity<CreateCourierResponse> createCourier(NewCourier request) {
        var command = valueOrThrow(CreateCourierCommand.create(request.getName()), HttpStatus.BAD_REQUEST);
        var courierId = valueOrThrow(handler.handle(command), HttpStatus.CONFLICT);
        return ResponseEntity.status(HttpStatus.CREATED).body(new CreateCourierResponse(courierId));
    }
}
