package microarch.delivery.adapters.in.http;

import static microarch.delivery.fixtures.DeliveryFixtures.DEFAULT_LOCATION;
import static microarch.delivery.fixtures.DeliveryFixtures.newAssignedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newCompletedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.core.ports.OrderRepository;
import microarch.delivery.testclient.api.GetOrdersApi;
import microarch.delivery.testclient.model.Location;
import microarch.delivery.testclient.model.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class GetOrdersControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private GetOrdersApi client;

    @Autowired
    private OrderRepository orders;

    @Test
    void readsOnlyActiveOrdersThroughGeneratedClient() {
        var created = newOrder();
        var assigned = newAssignedOrder();
        orders.add(created);
        orders.add(assigned);
        orders.add(newCompletedOrder());
        var location = new Location().x(DEFAULT_LOCATION.getX()).y(DEFAULT_LOCATION.getY());

        var response = client.getOrdersWithHttpInfo().block(REQUEST_TIMEOUT);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactlyInAnyOrder(
                new Order().id(created.getId()).location(location), new Order().id(assigned.getId()).location(location));
    }
}
