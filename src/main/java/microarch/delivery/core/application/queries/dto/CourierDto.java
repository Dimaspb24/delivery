package microarch.delivery.core.application.queries.dto;

import java.util.UUID;

public record CourierDto(UUID id, String name, LocationDto location) {

    public CourierDto(UUID id, String name, int x, int y) {
        this(id, name, new LocationDto(x, y));
    }
}
