package microarch.delivery.adapters.out.postgres.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import libs.errs.Error;
import libs.errs.Guard;
import lombok.Getter;
import org.springframework.data.domain.Persistable;

@Entity
@Getter
@Table(name = "outbox", indexes = @Index(name = "outbox_pending_aggregate_idx",
        columnList = "processed_on_utc, aggregate_type, aggregate_id, occurred_on_utc, id"))
public class OutboxMessage implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    @Column(name = "aggregate_type", nullable = false)
    private String aggregateType;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "occurred_on_utc", nullable = false)
    private Instant occurredOnUtc;

    @Column(name = "processed_on_utc")
    private Instant processedOnUtc;

    @Transient
    private boolean newMessage = true;

    protected OutboxMessage() {
    }

    OutboxMessage(UUID id, UUID aggregateId, String aggregateType, String eventType, String payload,
            Instant occurredOnUtc) {
        Error.throwIf(Guard.combine(
                Guard.againstNullOrEmpty(id, "id"),
                Guard.againstNullOrEmpty(aggregateId, "aggregateId"),
                Guard.againstNullOrEmpty(aggregateType, "aggregateType"),
                Guard.againstNullOrEmpty(eventType, "eventType"),
                Guard.againstNullOrEmpty(payload, "payload")));
        this.id = id;
        this.aggregateId = aggregateId;
        this.aggregateType = aggregateType;
        this.eventType = eventType;
        this.payload = payload;
        this.occurredOnUtc = Objects.requireNonNull(occurredOnUtc, "occurredOnUtc");
    }

    void markProcessed() {
        processedOnUtc = Instant.now();
    }

    @Override
    public boolean isNew() {
        return newMessage;
    }

    @PostLoad
    @PostPersist
    private void markPersisted() {
        newMessage = false;
    }
}
