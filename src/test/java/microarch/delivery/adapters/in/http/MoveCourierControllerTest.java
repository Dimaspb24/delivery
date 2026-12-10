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
import libs.errs.UnitResult;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class MoveCourierControllerTest {

    private final MoveCourierCommandHandler handler = mock(MoveCourierCommandHandler.class);
    private final MoveCourierController controller = new MoveCourierController(handler);

    @Test
    void passesTheCourierIdAndLocationToTheUseCase() {
        var courierId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(UnitResult.success());

        var response = controller.moveCourier(courierId, new Location(2, 1));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
        var command = ArgumentCaptor.forClass(MoveCourierCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getCourierId()).isEqualTo(courierId);
        assertThat(command.getValue().getLocation())
                .isEqualTo(microarch.delivery.core.domain.model.Location.mustCreate(2, 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 11})
    void rejectsCoordinatesOutsideTheMapBeforeCallingTheHandler(int x) {
        var courierId = UUID.randomUUID();
        var error = GeneralErrors.valueIsOutOfRange("x", x, 1, 10);

        assertThatExceptionOfType(HttpRequestException.class)
                .isThrownBy(() -> controller.moveCourier(courierId, new Location(x, 1)))
                .withMessage(error.getMessage())
                .satisfies(failure -> assertThat(failure.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(handler);
    }

    @Test
    void preservesTheUseCaseErrorForAnUnknownCourier() {
        var courierId = UUID.randomUUID();
        var error = GeneralErrors.notFound("courier", courierId);
        when(handler.handle(any())).thenReturn(UnitResult.failure(error));

        assertThatExceptionOfType(HttpRequestException.class)
                .isThrownBy(() -> controller.moveCourier(courierId, new Location(2, 1)))
                .withMessage(error.getMessage())
                .satisfies(failure -> assertThat(failure.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }
}
