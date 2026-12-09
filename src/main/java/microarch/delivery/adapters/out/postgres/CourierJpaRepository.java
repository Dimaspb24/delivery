package microarch.delivery.adapters.out.postgres;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.courier.Courier;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourierJpaRepository extends JpaRepository<Courier, UUID> {

    @Override
    @EntityGraph(attributePaths = "assignments")
    Optional<Courier> findById(UUID courierId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Courier c WHERE c.id = :courierId")
    Optional<Courier> findByIdForUpdate(@Param("courierId") UUID courierId);

    @Override
    @EntityGraph(attributePaths = "assignments")
    List<Courier> findAll();
}
