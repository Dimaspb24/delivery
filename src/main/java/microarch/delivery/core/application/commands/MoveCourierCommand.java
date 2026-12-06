package microarch.delivery.core.application.commands;

import java.util.UUID;
import microarch.delivery.core.domain.model.Location;

public record MoveCourierCommand(UUID courierId, Location location) {
}
