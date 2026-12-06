package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import libs.errs.UnitResult;
import org.springframework.http.HttpStatus;

public final class HttpRequestException extends RuntimeException {

    private final HttpStatus status;

    private HttpRequestException(HttpStatus status, Error error) {
        super(error.getMessage());
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static <T> T valueOrThrow(Result<T, Error> result, HttpStatus failureStatus) {
        if (result.isFailure()) {
            throw new HttpRequestException(failureStatus, result.getError());
        }
        return result.getValue();
    }

    public static void ensureSuccess(UnitResult<Error> result, HttpStatus failureStatus) {
        if (result.isFailure()) {
            throw new HttpRequestException(failureStatus, result.getError());
        }
    }
}
