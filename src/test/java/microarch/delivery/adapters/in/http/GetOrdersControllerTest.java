package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapperImpl;
import microarch.delivery.adapters.in.http.model.Order;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.dto.OrderDto;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GetOrdersControllerTest {

    private final GetNotCompletedOrdersQueryHandler handler = mock(GetNotCompletedOrdersQueryHandler.class);
    private final GetOrdersController controller = new GetOrdersController(handler, new DeliveryMapperImpl());

    @Test
    void mapsTheQueryResultToTheHttpResponse() {
        var orderId = UUID.randomUUID();
        when(handler.handle()).thenReturn(List.of(new OrderDto(orderId, Location.mustCreate(3, 5))));

        var response = controller.getOrders();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(
                new Order(orderId, new microarch.delivery.adapters.in.http.model.Location(3, 5)));
    }
}
