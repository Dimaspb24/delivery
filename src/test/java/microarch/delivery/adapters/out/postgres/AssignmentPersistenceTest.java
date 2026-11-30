package microarch.delivery.adapters.out.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import microarch.delivery.core.domain.model.order.OrderId;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;

class AssignmentPersistenceTest {

    @Test
    void savesAndLoadsCompletedAssignmentWithTypedUuidIdentifiers() {
        var registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.url", "jdbc:h2:mem:assignment_uuid;MODE=PostgreSQL")
                .applySetting("hibernate.connection.driver_class", "org.h2.Driver")
                .applySetting("hibernate.hbm2ddl.auto", "create-drop")
                .build();

        try (var sessions = new MetadataSources(registry)
                .addAnnotatedClass(Assignment.class)
                .buildMetadata()
                .buildSessionFactory()) {
            var orderId = OrderId.fromString("01890f4b-1ec7-7cc2-98c4-dc0c0c07398f");
            var assignment = Assignment.create(orderId, Volume.mustCreate(5), Location.mustCreate(4, 5))
                    .getValueOrThrow();
            assignment.complete(assignment.getLocation()).getOrElseThrow();
            var assignmentId = assignment.getId();
            sessions.inTransaction(session -> session.persist(assignment));

            sessions.inTransaction(session -> {
                var byId = session.find(Assignment.class, assignmentId);
                var byOrderId = session.createQuery("from Assignment a where a.orderId = :orderId", Assignment.class)
                        .setParameter("orderId", orderId)
                        .getSingleResult();

                assertThat(byId).isNotNull();
                assertThat(byId.getId()).isEqualTo(assignmentId);
                assertThat(byId.getOrderId()).isEqualTo(orderId);
                assertThat(byId.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
                assertThat(byOrderId.getId()).isEqualTo(assignmentId);
            });
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
