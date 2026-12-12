package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import libs.ddd.Aggregate;
import libs.ddd.DomainEvent;
import libs.ddd.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class OutboxDomainEventPublisher implements DomainEventPublisher {

    private final OutboxJpaRepository messages;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(Iterable<? extends Aggregate<?>> aggregates) {
        for (var aggregate : aggregates) {
            for (var event : aggregate.getDomainEvents()) {
                enqueue(aggregate, event);
            }
            aggregate.clearDomainEvents();
        }
    }

    private void enqueue(Aggregate<?> aggregate, DomainEvent event) {
        try {
            messages.save(new OutboxMessage(event.getEventId(), (UUID) aggregate.getId(),
                    Hibernate.getClass(aggregate).getSimpleName(), event.getClass().getName(),
                    objectMapper.writeValueAsString(event), event.getOccurredOnUtc()));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not encode domain event " + event.getEventId(), exception);
        }
    }
}
