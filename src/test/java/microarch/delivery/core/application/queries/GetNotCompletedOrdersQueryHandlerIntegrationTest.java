package microarch.delivery.core.application.queries;

import static microarch.delivery.fixtures.DeliveryFixtures.newAssignedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newCompletedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.application.queries.dto.OrderDto;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class GetNotCompletedOrdersQueryHandlerIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private GetNotCompletedOrdersQueryHandler handler;

    @Autowired
    private OrderRepository orders;

    @Test
    void returnsCreatedAndAssignedOrdersAsDtos() {
        var created = newOrder();
        var assigned = newAssignedOrder();
        orders.add(created);
        orders.add(assigned);
        orders.add(newCompletedOrder());

        assertThat(handler.handle()).containsExactlyInAnyOrder(
                new OrderDto(created.getId(), created.getLocation()),
                new OrderDto(assigned.getId(), assigned.getLocation()));
    }

    @Test
    void returnsEmptyListWhenAllOrdersAreCompleted() {
        orders.add(newCompletedOrder());

        assertThat(handler.handle()).isEmpty();
    }
}
