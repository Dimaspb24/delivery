package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapperImpl;
import microarch.delivery.adapters.in.http.model.Courier;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.application.queries.dto.LocationDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GetCouriersControllerTest {

    private final GetAllCouriersQueryHandler handler = mock(GetAllCouriersQueryHandler.class);
    private final GetCouriersController controller = new GetCouriersController(handler, new DeliveryMapperImpl());

    @Test
    void mapsTheQueryResultToTheHttpResponse() {
        var courierId = UUID.randomUUID();
        when(handler.handle()).thenReturn(List.of(new CourierDto(courierId, "Anna", new LocationDto(0, 1))));

        var response = controller.getCouriers();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(
                new Courier(courierId, "Anna", new Location(0, 1)));
    }
}
