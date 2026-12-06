package microarch.delivery.adapters.in.http;

import java.util.List;
import microarch.delivery.adapters.in.http.api.GetCouriersApi;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapper;
import microarch.delivery.adapters.in.http.model.Courier;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GetCouriersController implements GetCouriersApi {

    private final GetAllCouriersQueryHandler handler;
    private final DeliveryMapper mapper;

    public GetCouriersController(GetAllCouriersQueryHandler handler, DeliveryMapper mapper) {
        this.handler = handler;
        this.mapper = mapper;
    }

    @Override
    public ResponseEntity<List<Courier>> getCouriers() {
        return ResponseEntity.ok(handler.handle().stream().map(mapper::toHttp).toList());
    }
}
