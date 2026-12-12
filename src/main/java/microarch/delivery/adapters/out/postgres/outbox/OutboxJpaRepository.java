package microarch.delivery.adapters.out.postgres.outbox;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OutboxJpaRepository extends JpaRepository<OutboxMessage, UUID> {

    // A locked predecessor must still block later events for the same order.
    @Query(value = """
            SELECT candidate.*
            FROM outbox candidate
            WHERE candidate.processed_on_utc IS NULL
              AND candidate.id IN (
                  SELECT DISTINCT ON (aggregate_type, aggregate_id) id
                  FROM outbox
                  WHERE processed_on_utc IS NULL
                  ORDER BY aggregate_type, aggregate_id, occurred_on_utc, id
              )
            ORDER BY candidate.occurred_on_utc, candidate.id
            LIMIT :limit
            FOR UPDATE OF candidate SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxMessage> lockPending(@Param("limit") int limit);
}
