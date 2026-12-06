package microarch.delivery.adapters.in.http;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.util.UUID;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class MoveCourierControllerTest {

    private final MoveCourierCommandHandler handler = mock(MoveCourierCommandHandler.class);
    private final MockMvc mvc = standaloneSetup(new MoveCourierController(handler))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void movesCourierToZeroCoordinateThroughUseCase() throws Exception {
        when(handler.handle(any())).thenReturn(UnitResult.success());

        mvc.perform(post("/api/v1/couriers/{courierId}/move", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"x\":0,\"y\":1}"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
        verify(handler).handle(any());
    }

    @Test
    void returnsConflictForUnknownCourier() throws Exception {
        var courierId = UUID.randomUUID();
        var error = GeneralErrors.notFound("courier", courierId);
        when(handler.handle(any())).thenReturn(UnitResult.failure(error));

        mvc.perform(post("/api/v1/couriers/{courierId}/move", courierId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"x\":0,\"y\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(error.getCode()))
                .andExpect(jsonPath("$.message").value(error.getMessage()));
    }

    @Test
    void rejectsMalformedUuidBeforeUseCase() throws Exception {
        mvc.perform(post("/api/v1/couriers/{courierId}/move", "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"x\":0,\"y\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("request.invalid"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(handler);
    }
}
