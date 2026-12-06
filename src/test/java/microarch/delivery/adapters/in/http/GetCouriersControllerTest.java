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
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

class GetCouriersControllerTest {

    private final GetAllCouriersQueryHandler handler = mock(GetAllCouriersQueryHandler.class);
    private final MockMvc mvc = standaloneSetup(new GetCouriersController(handler, new DeliveryMapperImpl()))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void returnsCourierDtosFromUseCase() throws Exception {
        var courierId = UUID.randomUUID();
        when(handler.handle()).thenReturn(List.of(new CourierDto(courierId, "Anna", Location.mustCreate(0, 1))));

        mvc.perform(get("/api/v1/couriers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(courierId.toString()))
                .andExpect(jsonPath("$[0].name").value("Anna"))
                .andExpect(jsonPath("$[0].location.x").value(0))
                .andExpect(jsonPath("$[0].location.y").value(1));
    }
}
