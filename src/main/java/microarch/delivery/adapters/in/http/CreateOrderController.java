package microarch.delivery.adapters.in.http;

import static microarch.delivery.adapters.in.http.HttpRequestException.valueOrThrow;

import microarch.delivery.adapters.in.http.api.CreateOrderApi;
import microarch.delivery.adapters.in.http.model.CreateOrderResponse;
import microarch.delivery.adapters.in.http.model.NewOrder;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CreateOrderController implements CreateOrderApi {

    private final CreateOrderCommandHandler handler;

    public CreateOrderController(CreateOrderCommandHandler handler) {
        this.handler = handler;
    }

    @Override
    public ResponseEntity<CreateOrderResponse> createOrder(NewOrder request) {
        var address = request.getAddress();
        var command = valueOrThrow(CreateOrderCommand.create(request.getId(), address.getCountry(), address.getCity(),
                address.getStreet(), address.getHouse(), address.getApartment(), request.getVolume()),
                HttpStatus.BAD_REQUEST);
        var orderId = valueOrThrow(handler.handle(command), HttpStatus.CONFLICT);
        return ResponseEntity.status(HttpStatus.CREATED).body(new CreateOrderResponse(orderId));
    }
}
