package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.UUID;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.CreateCourierResponse;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class CreateCourierControllerTest {

    private final CreateCourierCommandHandler handler = mock(CreateCourierCommandHandler.class);
    private final CreateCourierController controller = new CreateCourierController(handler);

    @Test
    void passesTheNameToTheUseCaseAndReturnsTheCourierId() {
        var courierId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(Result.success(courierId));

        var response = controller.createCourier(new NewCourier("Anna"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new CreateCourierResponse(courierId));
        var command = ArgumentCaptor.forClass(CreateCourierCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getName()).isEqualTo("Anna");
    }

    @Test
    void preservesTheDomainErrorWhenNameContainsOnlySpaces() {
        var error = GeneralErrors.valueIsRequired("name");

        assertThatExceptionOfType(HttpRequestException.class)
                .isThrownBy(() -> controller.createCourier(new NewCourier(" ")))
                .withMessage(error.getMessage())
                .satisfies(failure -> {
                    assertThat(failure.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(failure.getCode()).isEqualTo(error.getCode());
                });
        verifyNoInteractions(handler);
    }
}
