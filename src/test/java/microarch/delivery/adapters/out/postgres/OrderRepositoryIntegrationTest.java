package microarch.delivery.adapters.out.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrderRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    private static final Location LOCATION = Location.mustCreate(4, 5);
    private static final Volume VOLUME = Volume.mustCreate(5);

    @Autowired
    private OrderRepository orders;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void addsRestoresAndUpdatesOrder() {
        var order = createOrder();
        transactions.executeWithoutResult(status -> orders.add(order));

        var restored = orders.findById(order.getId()).orElseThrow();
        assertThat(restored.getLocation()).isEqualTo(LOCATION);
        assertThat(restored.getVolume()).isEqualTo(VOLUME);
        assertThat(restored.getStatus()).isEqualTo(Order.Status.CREATED);

        restored.assign().getOrElseThrow();
        transactions.executeWithoutResult(status -> orders.update(restored));

        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(orders.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void queriesCreatedAndAssignedOrdersSeparately() {
        var created = createOrder();
        var assigned = createOrder();
        var completed = createOrder();
        assigned.assign().getOrElseThrow();
        completed.assign().getOrElseThrow();
        completed.complete().getOrElseThrow();

        assertThat(orders.findAnyCreated()).isEmpty();
        transactions.executeWithoutResult(status -> {
            orders.add(created);
            orders.add(assigned);
            orders.add(completed);
        });

        assertThat(orders.findAnyCreated().map(Order::getId)).contains(created.getId());
        assertThat(orders.findAllAssigned()).extracting(Order::getId).containsExactly(assigned.getId());
    }

    @Test
    void addingExistingOrderDoesNotOverwriteIt() {
        var order = createOrder();
        transactions.executeWithoutResult(status -> orders.add(order));

        var existing = orders.findById(order.getId()).orElseThrow();
        existing.assign().getOrElseThrow();

        assertThatThrownBy(() -> orders.add(existing)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.CREATED);
    }

    @Test
    void updatingMissingOrderDoesNotInsertIt() {
        var order = createOrder();

        assertThatThrownBy(() -> orders.update(order)).isInstanceOf(DataRetrievalFailureException.class);
        assertThat(orders.findById(order.getId())).isEmpty();
    }

    private static Order createOrder() {
        return Order.create(UUID.randomUUID(), LOCATION, VOLUME).getValueOrThrow();
    }
}
