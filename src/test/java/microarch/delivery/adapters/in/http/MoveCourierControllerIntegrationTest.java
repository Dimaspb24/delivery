package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.testclient.api.MoveCourierApi;
import microarch.delivery.testclient.model.Error;
import microarch.delivery.testclient.model.Location;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;

class MoveCourierControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private MoveCourierApi client;

    @Autowired
    private CourierRepository couriers;

    @Test
    void movesCourierToZeroCoordinateThroughGeneratedClient() {
        var origin = microarch.delivery.core.domain.model.Location.mustCreate(1, 1);
        var courier = Courier.create("Anna", origin).getValueOrThrow();
        couriers.add(courier);

        var response = client.moveCourierWithHttpInfo(courier.getId(), new Location().x(0).y(1)).block(REQUEST_TIMEOUT);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
        assertThat(couriers.findById(courier.getId())).hasValueSatisfying(saved ->
                assertThat(saved.getLocation()).isEqualTo(microarch.delivery.core.domain.model.Location.mustCreate(0, 1)));
    }

    @Test
    void returnsConflictWithDomainCodeAndMessageForUnknownCourier() {
        var courierId = UUID.randomUUID();
        var expected = GeneralErrors.notFound("courier", courierId);

        assertThatExceptionOfType(WebClientResponseException.class)
                .isThrownBy(() -> client.moveCourier(courierId, new Location().x(0).y(1)).block(REQUEST_TIMEOUT))
                .satisfies(failure -> {
                    assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(failure.getResponseBodyAs(Error.class)).isNotNull().satisfies(error -> {
                        assertThat(error.getCode()).isEqualTo(expected.getCode());
                        assertThat(error.getMessage()).isEqualTo(expected.getMessage());
                    });
                });
    }
}
