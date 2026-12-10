package microarch.delivery.adapters.in.http;

import java.util.List;
import lombok.RequiredArgsConstructor;
import microarch.delivery.adapters.in.http.api.GetOrdersApi;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapper;
import microarch.delivery.adapters.in.http.model.Order;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GetOrdersController implements GetOrdersApi {

    private final GetNotCompletedOrdersQueryHandler handler;
    private final DeliveryMapper mapper;

    @Override
    public ResponseEntity<List<Order>> getOrders() {
        return ResponseEntity.ok(handler.handle().stream().map(mapper::toHttp).toList());
    }
}
