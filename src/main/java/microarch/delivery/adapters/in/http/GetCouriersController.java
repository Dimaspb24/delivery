package microarch.delivery.adapters.in.http;

import java.util.List;
import lombok.RequiredArgsConstructor;
import microarch.delivery.adapters.in.http.api.GetCouriersApi;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapper;
import microarch.delivery.adapters.in.http.model.Courier;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GetCouriersController implements GetCouriersApi {

    private final GetAllCouriersQueryHandler handler;
    private final DeliveryMapper mapper;

    @Override
    public ResponseEntity<List<Courier>> getCouriers() {
        return ResponseEntity.ok(handler.handle().stream().map(mapper::toHttp).toList());
    }
}
