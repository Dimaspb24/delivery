package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.util.UUID;
import libs.errs.Result;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.config.JacksonConfig;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;

class CreateOrderControllerTest {

    private final CreateOrderCommandHandler handler = mock(CreateOrderCommandHandler.class);
    private final MockMvc mvc = standaloneSetup(new CreateOrderController(handler))
            .setControllerAdvice(new GlobalExceptionHandler())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(new JacksonConfig().objectMapper()))
            .build();

    @Test
    void createsOrderWithZeroVolumeThroughUseCase() throws Exception {
        var orderId = UUID.randomUUID();
        when(handler.handle(any())).thenAnswer(invocation -> {
            CreateOrderCommand command = invocation.getArgument(0);
            assertThat(command.getVolume().getLiters()).isZero();
            return Result.success(command.getOrderId());
        });

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "%s",
                                  "address": {
                                    "country": "RU", "city": "Moscow", "street": "Lesnaya", "house": "1", "apartment": "2"
                                  },
                                  "volume": 0
                                }
                                """.formatted(orderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()));
    }

    @Test
    void rejectsMissingOrderAddressBeforeUseCase() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"%s\",\"volume\":0}".formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("request.invalid"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(handler);
    }

    @Test
    void rejectsFractionalVolumeBeforeUseCase() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "%s",
                                  "address": {
                                    "country": "RU", "city": "Moscow", "street": "Lesnaya", "house": "1", "apartment": "2"
                                  },
                                  "volume": 0.9
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("request.invalid"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(handler);
    }
}
