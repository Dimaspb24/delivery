package microarch.delivery.core.application.queries.dto;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;

public record CourierDto(UUID id, String name, Location location) {
}
