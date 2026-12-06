package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public final class HttpRequestException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    private HttpRequestException(HttpStatus status, Error error) {
        super(error.getMessage());
        this.status = status;
        this.code = error.getCode();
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
