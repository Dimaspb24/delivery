package microarch.delivery.adapters.out.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CourierRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    private static final Location LOCATION = Location.mustCreate(4, 5);
    private static final Volume VOLUME = Volume.mustCreate(5);

    @Autowired
    private CourierRepository couriers;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void restoresCourierWithAssignmentsAndUpdatesTheAggregate() {
        var courier = Courier.create("Маша", LOCATION).getValueOrThrow();
        var firstOrder = UUID.randomUUID();
        var secondOrder = UUID.randomUUID();
        courier.assignOrder(firstOrder, VOLUME, LOCATION).getOrElseThrow();
        courier.assignOrder(secondOrder, VOLUME, LOCATION).getOrElseThrow();
        transactions.executeWithoutResult(status -> couriers.add(courier));

        var restored = couriers.findById(courier.getId()).orElseThrow();
        assertThat(restored.getName()).isEqualTo("Маша");
        assertThat(restored.getLocation()).isEqualTo(LOCATION);
        assertThat(restored.getMaxVolume()).isEqualTo(Volume.mustCreate(20));
        assertThat(restored.getAssignments()).hasSize(2);
        assertThat(couriers.findById(UUID.randomUUID())).isEmpty();

        var destination = Location.mustCreate(5, 5);
        restored.moveTo(destination).getOrElseThrow();
        restored.completeAssignment(firstOrder).getOrElseThrow();
        transactions.executeWithoutResult(status -> couriers.update(restored));

        var updated = couriers.findById(courier.getId()).orElseThrow();
        assertThat(updated.getLocation()).isEqualTo(destination);
        assertThat(updated.getAssignments()).filteredOn(assignment -> assignment.getOrderId().equals(firstOrder))
                .singleElement().satisfies(assignment -> {
                    assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
                    assertThat(assignment.getLocation()).isEqualTo(LOCATION);
                    assertThat(assignment.getVolume()).isEqualTo(VOLUME);
                });
    }

    @Test
    void findsAllCouriersWithTheirAssignmentsOutsideTheTransaction() {
        var busy = Courier.create("Маша", LOCATION).getValueOrThrow();
        var idle = Courier.create("Петя", LOCATION).getValueOrThrow();
        var orderId = UUID.randomUUID();
        busy.assignOrder(orderId, VOLUME, LOCATION).getOrElseThrow();
        transactions.executeWithoutResult(status -> {
            couriers.add(busy);
            couriers.add(idle);
        });

        var restored = couriers.findAll();

        assertThat(restored).extracting(Courier::getId).containsExactlyInAnyOrder(busy.getId(), idle.getId());
        assertThat(restored).filteredOn(courier -> courier.getId().equals(busy.getId()))
                .singleElement().satisfies(courier -> assertThat(courier.getAssignments())
                        .singleElement().satisfies(assignment -> assertThat(assignment.getOrderId()).isEqualTo(orderId)));
    }

    @Test
    void addingExistingCourierDoesNotOverwriteIt() {
        var courier = Courier.create("Маша", LOCATION).getValueOrThrow();
        transactions.executeWithoutResult(status -> couriers.add(courier));

        var existing = couriers.findById(courier.getId()).orElseThrow();
        existing.moveTo(Location.mustCreate(5, 5)).getOrElseThrow();

        assertThatThrownBy(() -> couriers.add(existing)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(couriers.findById(courier.getId()).orElseThrow().getLocation()).isEqualTo(LOCATION);
    }

    @Test
    void updatingMissingCourierDoesNotInsertIt() {
        var courier = Courier.create("Маша", LOCATION).getValueOrThrow();

        assertThatThrownBy(() -> couriers.update(courier)).isInstanceOf(DataRetrievalFailureException.class);
        assertThat(couriers.findById(courier.getId())).isEmpty();
    }
}
