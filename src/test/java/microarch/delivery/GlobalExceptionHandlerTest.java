package microarch.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import microarch.delivery.adapters.in.http.model.Error;
import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.WebRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returnsHttpStatusCodeForRequestRejectedBeforeTheUseCase() throws Exception {
        var response = handler.handleException(new TypeMismatchException("invalid", Integer.class),
                mock(WebRequest.class));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isInstanceOfSatisfying(Error.class, error -> {
            assertThat(error.getCode()).isEqualTo(400);
            assertThat(error.getMessage()).isNotBlank();
        });
    }

    @Test
    void returnsGenericConflictForOptimisticLockingFailure() {
        var response = handler.handleOptimisticLockingFailure();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody())
                .isEqualTo(new Error(409, "Не удалось выполнить операцию из-за конфликта данных"));
    }

    @Test
    void returnsGenericCodeAndMessageForUnexpectedFailure() {
        var response = handler.handleUnexpected(new IllegalStateException("Internal exception details"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo(new Error(500, "Внутренняя ошибка сервиса"));
    }
}
