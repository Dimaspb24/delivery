package microarch.delivery.adapters.in.quartz;

import static microarch.delivery.fixtures.DeliveryFixtures.newCourier;
import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.quartz.JobDetail;
import org.quartz.Scheduler;
import org.springframework.beans.factory.annotation.Autowired;

class AssignOrdersJobIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private Scheduler scheduler;

    @Autowired
    private JobDetail assignOrdersJobDetail;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private CourierRepository couriers;

    @Test
    void schedulerAssignsOrdersUsingTheSpringUseCase() throws Exception {
        var first = newOrder();
        var second = newOrder();
        orders.add(first);
        orders.add(second);
        couriers.add(newCourier());

        assertThat(assignOrdersJobDetail.isConcurrentExecutionDisallowed()).isTrue();

        scheduler.start();
        try {
            await().atMost(Duration.ofSeconds(6)).untilAsserted(() -> {
                assertThat(orders.findById(first.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.ASSIGNED);
                assertThat(orders.findById(second.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.ASSIGNED);
            });
        } finally {
            scheduler.standby();
        }
    }
}
