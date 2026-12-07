package microarch.delivery.core.ports;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.Address;
import microarch.delivery.core.domain.model.Location;

public interface GeoClient {

    Result<Location, Error> getLocation(Address address);

    final class Errors {

        private static final String UNAVAILABLE = "geo.unavailable";
        private static final String INVALID_RESPONSE = "geo.invalid.response";

        private Errors() {
        }

        public static Error unavailable() {
            return Error.of(UNAVAILABLE, "Сервис Geo недоступен или не ответил вовремя");
        }

        public static Error invalidResponse() {
            return Error.of(INVALID_RESPONSE, "Сервис Geo вернул некорректную точку доставки");
        }

        public static boolean isGeoFailure(Error error) {
            return UNAVAILABLE.equals(error.getCode()) || INVALID_RESPONSE.equals(error.getCode());
        }
    }
}
