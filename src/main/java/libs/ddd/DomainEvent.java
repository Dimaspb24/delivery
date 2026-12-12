package libs.ddd;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochRandomGenerator;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.time.Instant;
import java.util.UUID;

@Getter
public abstract class DomainEvent extends ApplicationEvent {
    private static final TimeBasedEpochRandomGenerator EVENT_IDS = Generators.timeBasedEpochRandomGenerator();

    private final Instant occurredOnUtc;
    private final UUID eventId;

    protected DomainEvent() {
        this.eventId = EVENT_IDS.generate();
        this.occurredOnUtc = Instant.now();
    }

    @JsonIgnore
    @Override
    public Object getSource() {
        return super.getSource();
    }
}
