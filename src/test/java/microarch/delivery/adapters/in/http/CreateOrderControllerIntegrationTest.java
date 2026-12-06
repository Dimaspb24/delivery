package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.UUID;
import microarch.delivery.core.ports.OrderRepository;
import microarch.delivery.testclient.api.CreateOrderApi;
import microarch.delivery.testclient.model.Address;
import microarch.delivery.testclient.model.Error;
import microarch.delivery.testclient.model.NewOrder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

class CreateOrderControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private OrderRepository orders;

    @Test
    void createsAZeroVolumeOrderAndReturnsTheSameIdOnRetry() {
        var client = new CreateOrderApi(apiClient());
        var orderId = UUID.randomUUID();
        var address = new Address().country("RU").city("Moscow").street("Lesnaya").house("1").apartment("2");
        var request = new NewOrder().id(orderId).address(address).volume(0);

        var created = client.createOrderWithHttpInfo(request);
        var repeated = client.createOrderWithHttpInfo(request.volume(3));

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull().satisfies(body -> assertThat(body.getOrderId()).isEqualTo(orderId));
        assertThat(repeated.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(repeated.getBody()).isEqualTo(created.getBody());
        assertThat(orders.findById(orderId)).hasValueSatisfying(order -> {
            assertThat(order.getVolume().getLiters()).isZero();
        });
    }

    @Test
    void rejectsOrderWithoutAnAddress() {
        var client = new CreateOrderApi(apiClient());
        var orderId = UUID.randomUUID();

        assertThatExceptionOfType(HttpClientErrorException.class)
                .isThrownBy(() -> client.createOrder(new NewOrder().id(orderId).volume(0)))
                .satisfies(failure -> {
                    assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(failure.getResponseBodyAs(Error.class)).isNotNull().satisfies(error -> {
                        assertThat(error.getCode()).isEqualTo("request.invalid");
                        assertThat(error.getMessage()).isNotBlank();
                    });
                });
        assertThat(orders.findById(orderId)).isEmpty();
    }
}
