package microarch.delivery.adapters.in.http;

import static microarch.delivery.fixtures.DeliveryFixtures.newAssignedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newCourierWithAssignment;
import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import microarch.delivery.testclient.api.CompleteOrderApi;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class CompleteOrderControllerIntegrationTest extends DeliveryHttpIntegrationTestBase {

    @Autowired
    private CompleteOrderApi client;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private CourierRepository couriers;

    @Test
    void completesAssignedOrderThroughGeneratedClient() {
        var order = newAssignedOrder();
        var courier = newCourierWithAssignment(order.getId(), order.getVolume());
        orders.add(order);
        couriers.add(courier);

        var response = client.completeOrderWithHttpInfo(courier.getId(), order.getId()).block(REQUEST_TIMEOUT);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
        assertThat(orders.findById(order.getId()))
                .hasValueSatisfying(saved -> assertThat(saved.getStatus()).isEqualTo(Order.Status.COMPLETED));
    }
}
