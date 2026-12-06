package microarch.delivery.adapters.out.postgres;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderJpaRepository extends JpaRepository<Order, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO orders (id, x, y, volume, status, version)
            VALUES (:id, :x, :y, :volume, :status, 0)
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(@Param("id") UUID id, @Param("x") int x, @Param("y") int y, @Param("volume") int volume,
            @Param("status") String status);

    Optional<Order> findFirstByStatus(Order.Status status);

    List<Order> findAllByStatus(Order.Status status);
}
