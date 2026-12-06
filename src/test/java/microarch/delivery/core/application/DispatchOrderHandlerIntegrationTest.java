package microarch.delivery.core.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DispatchOrderHandlerIntegrationTest extends PostgresIntegrationTestBase {

    private static final Location LOCATION = Location.mustCreate(4, 5);
    private static final Volume VOLUME = Volume.mustCreate(5);

    @Autowired
    private OrderRepository orders;

    @Autowired
    private CourierRepository couriers;

    @Autowired
    private DispatchOrderHandler dispatch;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void dispatchCommitsOrderAndCourierTogether() {
        var order = createOrder();
        var courier = Courier.create("Маша", LOCATION).getValueOrThrow();
        transactions.executeWithoutResult(status -> {
            orders.add(order);
            couriers.add(courier);
        });

        var winner = dispatch.handle().getValueOrThrow();

        assertThat(winner.getId()).isEqualTo(courier.getId());
        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(couriers.findById(courier.getId()).orElseThrow().getAssignments())
                .singleElement().satisfies(assignment -> assertThat(assignment.getOrderId()).isEqualTo(order.getId()));
    }

    @Test
    void dispatchRollsBackBothAggregatesWhenTheAssignmentCannotBeStored() {
        var order = createOrder();
        var existing = Courier.create("Вера", LOCATION).getValueOrThrow();
        var available = Courier.create("Маша", LOCATION).getValueOrThrow();
        existing.assignOrder(order.getId(), Volume.mustCreate(20), LOCATION).getOrElseThrow();
        transactions.executeWithoutResult(status -> {
            orders.add(order);
            couriers.add(existing);
            couriers.add(available);
        });

        assertThatThrownBy(dispatch::handle).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(orders.findAnyCreated().map(Order::getId)).contains(order.getId());
        assertThat(couriers.findById(available.getId()).orElseThrow().getAssignments()).isEmpty();
        assertThat(couriers.findById(existing.getId()).orElseThrow().getAssignments()).hasSize(1);
    }

    private static Order createOrder() {
        return Order.create(UUID.randomUUID(), LOCATION, VOLUME).getValueOrThrow();
    }
}
