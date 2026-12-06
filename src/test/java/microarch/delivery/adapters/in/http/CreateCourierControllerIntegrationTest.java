package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import libs.errs.GeneralErrors;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.testclient.api.CreateCourierApi;
import microarch.delivery.testclient.model.Error;
import microarch.delivery.testclient.model.NewCourier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;

class CreateCourierControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private CreateCourierApi client;

    @Autowired
    private CourierRepository couriers;

    @Test
    void createsCourierThroughGeneratedClient() {

        var response = client.createCourierWithHttpInfo(new NewCourier().name("Anna")).block(REQUEST_TIMEOUT);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull().satisfies(body ->
                assertThat(couriers.findById(body.getCourierId())).hasValueSatisfying(courier ->
                        assertThat(courier.getName()).isEqualTo("Anna")));
    }

    @Test
    void returnsValidationCodeAndMessageForBlankName() {
        var expected = GeneralErrors.valueIsRequired("name");

        assertThatExceptionOfType(WebClientResponseException.class)
                .isThrownBy(() -> client.createCourier(new NewCourier().name(" ")).block(REQUEST_TIMEOUT))
                .satisfies(failure -> {
                    assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(failure.getResponseBodyAs(Error.class)).isNotNull().satisfies(error -> {
                        assertThat(error.getCode()).isEqualTo(expected.getCode());
                        assertThat(error.getMessage()).isEqualTo(expected.getMessage());
                    });
                });
    }
}
