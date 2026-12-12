package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import microarch.delivery.core.ports.DomainEventProducer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class PublishOrderOutboxJob {

    private static final int BATCH_SIZE = 20;

    private final OutboxJpaRepository messages;
    private final DomainEventProducer producer;
    private final TransactionTemplate transactions;
    private final ObjectMapper objectMapper;

    @Scheduled(cron = "${app.jobs.publish-order-outbox.cron}")
    public void run() {
        transactions.executeWithoutResult(transaction -> publishBatch());
    }

    private void publishBatch() {
        for (var message : messages.lockPending(BATCH_SIZE)) {
            try {
                producer.produce(decode(message));
            } catch (RuntimeException failure) {
                log.error("Failed to publish outbox event {}", message.getId(), failure);
                continue;
            }
            message.markProcessed();
        }
    }

    private DomainEvent decode(OutboxMessage message) {
        try {
            var eventClass = Class.forName(message.getEventType(), false, DomainEvent.class.getClassLoader())
                    .asSubclass(DomainEvent.class);
            return objectMapper.readValue(message.getPayload(), eventClass);
        } catch (ClassNotFoundException | ClassCastException | JsonProcessingException exception) {
            throw new IllegalStateException("Could not decode outbox event " + message.getId(), exception);
        }
    }
}
