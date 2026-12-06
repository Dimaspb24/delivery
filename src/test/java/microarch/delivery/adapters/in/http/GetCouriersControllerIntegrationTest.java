package microarch.delivery.adapters.in.http;

import static microarch.delivery.fixtures.DeliveryFixtures.DEFAULT_LOCATION;
import static microarch.delivery.fixtures.DeliveryFixtures.newCourier;
import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.testclient.api.GetCouriersApi;
import microarch.delivery.testclient.model.Courier;
import microarch.delivery.testclient.model.Location;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class GetCouriersControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private GetCouriersApi client;

    @Autowired
    private CourierRepository couriers;

    @Test
    void readsCouriersThroughGeneratedClient() {
        var courier = newCourier("Anna");
        couriers.add(courier);

        var response = client.getCouriersWithHttpInfo().block(REQUEST_TIMEOUT);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(new Courier().id(courier.getId()).name("Anna")
                .location(new Location().x(DEFAULT_LOCATION.getX()).y(DEFAULT_LOCATION.getY())));
    }
}
