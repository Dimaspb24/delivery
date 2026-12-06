package microarch.delivery.adapters.out.postgres;

import static microarch.delivery.fixtures.DeliveryFixtures.DEFAULT_LOCATION;
import static microarch.delivery.fixtures.DeliveryFixtures.DEFAULT_VOLUME;
import static microarch.delivery.fixtures.DeliveryFixtures.newAssignedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newCompletedOrder;
import static microarch.delivery.fixtures.DeliveryFixtures.newOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;

class OrderRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private OrderRepository repository;

    @Test
    void addsRestoresAndUpdatesOrder() {
        var order = newOrder();
        repository.add(order);

        var restored = repository.findById(order.getId()).orElseThrow();
        assertThat(restored.getLocation()).isEqualTo(DEFAULT_LOCATION);
        assertThat(restored.getVolume()).isEqualTo(DEFAULT_VOLUME);
        assertThat(restored.getStatus()).isEqualTo(Order.Status.CREATED);

        restored.assign().getOrElseThrow();
        repository.update(restored);

        assertThat(repository.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.ASSIGNED);
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void findsAnyCreatedOrderAndAllAssignedOrdersAcrossStatuses() {
        var firstAssigned = newAssignedOrder();
        var secondAssigned = newAssignedOrder();
        var completed = newCompletedOrder();
        repository.add(firstAssigned);
        repository.add(secondAssigned);
        repository.add(completed);

        assertThat(repository.findAnyCreated()).isEmpty();

        var firstCreated = newOrder();
        var secondCreated = newOrder();
        repository.add(firstCreated);
        repository.add(secondCreated);

        assertThat(repository.findAnyCreated().orElseThrow().getId())
                .isIn(firstCreated.getId(), secondCreated.getId());
        assertThat(repository.findAllAssigned()).extracting(Order::getId)
                .containsExactlyInAnyOrder(firstAssigned.getId(), secondAssigned.getId());
    }

    @Test
    void addingExistingOrderDoesNotOverwriteIt() {
        var order = newOrder();
        repository.add(order);

        var existing = repository.findById(order.getId()).orElseThrow();
        existing.assign().getOrElseThrow();

        assertThatThrownBy(() -> repository.add(existing)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(repository.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(Order.Status.CREATED);
    }

    @Test
    void addingIfAbsentLeavesExistingOrderUntouched() {
        var order = newCompletedOrder();
        repository.add(order);
        var duplicate = Order.create(order.getId(), Location.mustCreate(10, 10), Volume.mustCreate(9))
                .getValueOrThrow();

        repository.addIfAbsent(duplicate);

        var stored = repository.findById(order.getId()).orElseThrow();
        assertThat(stored.getLocation()).isEqualTo(order.getLocation());
        assertThat(stored.getVolume()).isEqualTo(order.getVolume());
        assertThat(stored.getStatus()).isEqualTo(Order.Status.COMPLETED);
    }

    @Test
    void updatingMissingOrderDoesNotInsertIt() {
        var order = newOrder();

        assertThatThrownBy(() -> repository.update(order)).isInstanceOf(DataRetrievalFailureException.class);
        assertThat(repository.findById(order.getId())).isEmpty();
    }
}
