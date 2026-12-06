package microarch.delivery.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.adapters.in.http.model.NewOrder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JacksonConfigTest {

    private final JacksonConfig config = new JacksonConfig();

    @Test
    void readsIntegerCoordinates() throws Exception {
        var location = config.objectMapper().readValue("{\"x\":0,\"y\":1}", Location.class);

        assertThat(location).isEqualTo(new Location(0, 1));
    }

    @ParameterizedTest
    @ValueSource(strings = { "0.9", "\"1\"", "true" })
    void rejectsCoordinatesThatAreNotIntegers(String coordinate) {
        var payload = "{\"x\":" + coordinate + ",\"y\":1}";

        assertThatThrownBy(() -> config.objectMapper().readValue(payload, Location.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void rejectsFractionalOrderVolume() {
        assertThatThrownBy(() -> config.objectMapper().readValue("{\"volume\":0.9}", NewOrder.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void rejectsNumericCourierName() {
        assertThatThrownBy(() -> config.objectMapper().readValue("{\"name\":123}", NewCourier.class))
                .isInstanceOf(MismatchedInputException.class);
    }
}
