package microarch.delivery;

import jakarta.validation.ConstraintViolationException;
import microarch.delivery.adapters.in.http.HttpRequestException;
import microarch.delivery.adapters.in.http.model.Error;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String INVALID_REQUEST = "request.invalid";
    private static final String CONCURRENT_MODIFICATION = "request.concurrent.modification";
    private static final String INTERNAL_ERROR = "server.internal";
    private static final String INTERNAL_ERROR_MESSAGE = "Внутренняя ошибка сервиса";

    @ExceptionHandler(HttpRequestException.class)
    public ResponseEntity<Error> handleUseCaseError(HttpRequestException exception) {
        return errorResponse(exception.getStatus(), exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Error> handleConstraintViolation() {
        return errorResponse(HttpStatus.BAD_REQUEST, INVALID_REQUEST, "Некорректные параметры запроса");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Error> handleOptimisticLockingFailure() {
        return errorResponse(HttpStatus.CONFLICT, CONCURRENT_MODIFICATION, "Данные были изменены другим запросом");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            LOG.error("Delivery request failed", exception);
        }
        var error = status.is5xxServerError()
                ? new Error(INTERNAL_ERROR, INTERNAL_ERROR_MESSAGE)
                : new Error(INVALID_REQUEST, "Некорректный запрос");
        return super.handleExceptionInternal(exception, error, headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Error> handleUnexpected(Exception exception) {
        LOG.error("Delivery request failed", exception);
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR, INTERNAL_ERROR_MESSAGE);
    }

    private ResponseEntity<Error> errorResponse(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new Error(code, message));
    }
}
