package microarch.delivery.adapters.in.http;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.util.UUID;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.config.JacksonConfig;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;

class CreateCourierControllerTest {

    private final CreateCourierCommandHandler handler = mock(CreateCourierCommandHandler.class);
    private final MockMvc mvc = standaloneSetup(new CreateCourierController(handler))
            .setControllerAdvice(new GlobalExceptionHandler())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(new JacksonConfig().objectMapper()))
            .build();

    @Test
    void createsCourierThroughUseCase() throws Exception {
        var courierId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(Result.success(courierId));

        mvc.perform(post("/api/v1/couriers").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Anna\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courierId").value(courierId.toString()));
        verify(handler).handle(any());
    }

    @Test
    void returnsTheDomainCodeWhenNameContainsOnlySpaces() throws Exception {
        mvc.perform(post("/api/v1/couriers").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("value.is.required"))
                .andExpect(jsonPath("$.message").value(GeneralErrors.valueIsRequired("name").getMessage()));
    }

    @Test
    void rejectsNumericNameBeforeUseCase() throws Exception {
        mvc.perform(post("/api/v1/couriers").contentType(MediaType.APPLICATION_JSON).content("{\"name\":123}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("request.invalid"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(handler);
    }
}
