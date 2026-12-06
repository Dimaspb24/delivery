package microarch.delivery.adapters.in.http;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.util.List;
import java.util.UUID;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapperImpl;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.dto.OrderDto;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

class GetOrdersControllerTest {

    private final GetNotCompletedOrdersQueryHandler handler = mock(GetNotCompletedOrdersQueryHandler.class);
    private final MockMvc mvc = standaloneSetup(new GetOrdersController(handler, new DeliveryMapperImpl()))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void returnsActiveOrderDtosFromUseCase() throws Exception {
        var orderId = UUID.randomUUID();
        when(handler.handle()).thenReturn(List.of(new OrderDto(orderId, Location.mustCreate(3, 5))));

        mvc.perform(get("/api/v1/orders/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(orderId.toString()))
                .andExpect(jsonPath("$[0].location.x").value(3))
                .andExpect(jsonPath("$[0].location.y").value(5));
    }
}
