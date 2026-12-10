package microarch.delivery.adapters.in.http;

import static microarch.delivery.adapters.out.grpc.GeoStubConfiguration.INVALID_LOCATION_STREET;
import static microarch.delivery.adapters.out.grpc.GeoStubConfiguration.KNOWN_STREET;
import static microarch.delivery.adapters.out.grpc.GeoStubConfiguration.MISSING_LOCATION_STREET;
import static microarch.delivery.adapters.out.grpc.GeoStubConfiguration.UNAVAILABLE_STREET;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.ports.OrderRepository;
import microarch.delivery.testclient.api.CreateOrderApi;
import microarch.delivery.testclient.model.Address;
import microarch.delivery.testclient.model.Error;
import microarch.delivery.testclient.model.NewOrder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

class CreateOrderControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private CreateOrderApi client;

    @Autowired
    private OrderRepository orders;

    @Test
    void createsAZeroVolumeOrderAndReturnsTheSameIdOnRetry() {
        var orderId = UUID.randomUUID();
        var address = address(KNOWN_STREET);
        var request = new NewOrder().id(orderId).address(address).volume(0);

        var created = client.createOrderWithHttpInfo(request).block(REQUEST_TIMEOUT);
        var repeated = client.createOrderWithHttpInfo(request.address(address(UNAVAILABLE_STREET)).volume(3)).block(REQUEST_TIMEOUT);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull().satisfies(body -> assertThat(body.getOrderId()).isEqualTo(orderId));
        assertThat(repeated.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(repeated.getBody()).isEqualTo(created.getBody());
        assertThat(orders.findById(orderId)).hasValueSatisfying(order -> {
            assertThat(order.getVolume().getLiters()).isZero();
            assertThat(order.getLocation()).isEqualTo(Location.mustCreate(6, 6));
        });
    }

    @Test
    void rejectsFractionalOrderVolume() {
        var orderId = UUID.randomUUID();
        var request = """
                {
                  "id": "%s",
                  "address": {"country": "RU", "city": "Moscow", "street": "Lesnaya", "house": "1", "apartment": "2"},
                  "volume": 1.9
                }
                """.formatted(orderId);
        var http = WebTestClient.bindToServer()
                .baseUrl(client.getApiClient().getBasePath())
                .responseTimeout(REQUEST_TIMEOUT)
                .build();

        http.post().uri("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isNumber()
                .jsonPath("$.code").isEqualTo(400);
        assertThat(orders.findById(orderId)).isEmpty();
    }

    @Test
    void rejectsOrderWithoutAnAddress() {
        var orderId = UUID.randomUUID();

        assertThatExceptionOfType(WebClientResponseException.class)
                .isThrownBy(() -> client.createOrder(new NewOrder().id(orderId).volume(0)).block(REQUEST_TIMEOUT))
                .satisfies(failure -> {
                    assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(failure.getResponseBodyAs(Error.class)).isNotNull().satisfies(error -> {
                        assertThat(error.getCode()).isEqualTo(400);
                        assertThat(error.getMessage()).isNotBlank();
                    });
                });
        assertThat(orders.findById(orderId)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {UNAVAILABLE_STREET, MISSING_LOCATION_STREET})
    void returnsInternalServerErrorForTechnicalGeoFailure(String street) {
        assertGeoFailureWithoutPersistingOrder(street, HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервиса");
    }

    @Test
    void returnsSpecificLocationErrorForOutOfBoundsCoordinates() {
        var error = GeneralErrors.valueIsOutOfRange("x", 11, 1, 10);
        assertGeoFailureWithoutPersistingOrder(INVALID_LOCATION_STREET, HttpStatus.CONFLICT, error.getMessage());
    }

    private void assertGeoFailureWithoutPersistingOrder(String street, HttpStatus status, String expectedMessage) {
        var orderId = UUID.randomUUID();
        var request = new NewOrder().id(orderId).address(address(street)).volume(5);

        assertThatExceptionOfType(WebClientResponseException.class)
                .isThrownBy(() -> client.createOrder(request).block(REQUEST_TIMEOUT))
                .satisfies(failure -> {
                    assertThat(failure.getStatusCode()).isEqualTo(status);
                    assertThat(failure.getResponseBodyAs(Error.class)).isNotNull().satisfies(error -> {
                        assertThat(error.getCode()).isEqualTo(status.value());
                        assertThat(error.getMessage()).isEqualTo(expectedMessage);
                    });
                });
        assertThat(orders.findById(orderId)).isEmpty();
    }

    private Address address(String street) {
        return new Address().country("RU").city("Moscow").street(street).house("1").apartment("2");
    }
}
