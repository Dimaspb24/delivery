package microarch.delivery.adapters.in.http;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.util.UUID;
import libs.errs.UnitResult;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

class CompleteOrderControllerTest {

    private final CompleteOrderCommandHandler handler = mock(CompleteOrderCommandHandler.class);
    private final MockMvc mvc = standaloneSetup(new CompleteOrderController(handler))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void completesOrderThroughUseCase() throws Exception {
        when(handler.handle(any())).thenReturn(UnitResult.success());

        mvc.perform(post("/api/v1/couriers/{courierId}/orders/{orderId}/complete", UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
        verify(handler).handle(any());
    }
}
