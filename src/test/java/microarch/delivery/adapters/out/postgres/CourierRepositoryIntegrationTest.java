package microarch.delivery.adapters.out.postgres;

import static microarch.delivery.fixtures.DeliveryFixtures.DEFAULT_LOCATION;
import static microarch.delivery.fixtures.DeliveryFixtures.DEFAULT_VOLUME;
import static microarch.delivery.fixtures.DeliveryFixtures.newCourier;
import static microarch.delivery.fixtures.DeliveryFixtures.newCourierWithAssignment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;

class CourierRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private CourierRepository repository;

    @Test
    void persistsCourierAndUpdatesItsAssignments() {
        var firstOrder = UUID.randomUUID();
        var secondOrder = UUID.randomUUID();
        var courier = newCourierWithAssignment(firstOrder, DEFAULT_VOLUME);
        courier.assignOrder(secondOrder, DEFAULT_VOLUME, DEFAULT_LOCATION).getOrElseThrow();
        repository.add(courier);

        var restored = repository.findById(courier.getId()).orElseThrow();
        assertThat(restored.getName()).isEqualTo("Маша");
        assertThat(restored.getLocation()).isEqualTo(DEFAULT_LOCATION);
        assertThat(restored.getMaxVolume()).isEqualTo(Volume.mustCreate(20));
        assertThat(restored.getAssignments()).extracting(Assignment::getOrderId)
                .containsExactlyInAnyOrder(firstOrder, secondOrder);

        var destination = Location.mustCreate(5, 5);
        restored.moveTo(destination).getOrElseThrow();
        restored.completeAssignment(firstOrder).getOrElseThrow();
        repository.update(restored);

        var updated = repository.findById(courier.getId()).orElseThrow();
        assertThat(updated.getLocation()).isEqualTo(destination);
        assertThat(updated.getAssignments())
                .extracting(Assignment::getOrderId, Assignment::getStatus, Assignment::getLocation, Assignment::getVolume)
                .containsExactlyInAnyOrder(
                        tuple(firstOrder, AssignmentStatus.COMPLETED, DEFAULT_LOCATION, DEFAULT_VOLUME),
                        tuple(secondOrder, AssignmentStatus.ASSIGNED, DEFAULT_LOCATION, DEFAULT_VOLUME));
    }

    @Test
    void findsAllCouriersWithTheirAssignmentsOutsideTheTransaction() {
        var orderId = UUID.randomUUID();
        var busy = newCourierWithAssignment(orderId, DEFAULT_VOLUME);
        var idle = newCourier("Петя");
        repository.add(busy);
        repository.add(idle);

        var restored = repository.findAll();

        assertThat(restored).extracting(Courier::getId).containsExactlyInAnyOrder(busy.getId(), idle.getId());
        var restoredBusy = restored.stream().filter(courier -> courier.getId().equals(busy.getId()))
                .findFirst().orElseThrow();
        assertThat(restoredBusy.getAssignments()).extracting(Assignment::getOrderId).containsExactly(orderId);
    }

    @Test
    void addingExistingCourierDoesNotOverwriteIt() {
        var courier = newCourier();
        repository.add(courier);

        var existing = repository.findById(courier.getId()).orElseThrow();
        existing.moveTo(Location.mustCreate(5, 5)).getOrElseThrow();

        assertThatThrownBy(() -> repository.add(existing)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(repository.findById(courier.getId()).orElseThrow().getLocation()).isEqualTo(DEFAULT_LOCATION);
    }

    @Test
    void updatingMissingCourierDoesNotInsertIt() {
        var courier = newCourier();

        assertThatThrownBy(() -> repository.update(courier)).isInstanceOf(DataRetrievalFailureException.class);
        assertThat(repository.findById(courier.getId())).isEmpty();
    }
}
