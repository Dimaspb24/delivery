package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.Test;

class MoveCourierCommandTest {

    @Test
    void moveCourierRequiresAnIdAndLocation() {
        assertThat(MoveCourierCommand.create(new UUID(0, 0), Location.mustCreate(1, 1)).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("courierId"));
        assertThat(MoveCourierCommand.create(UUID.randomUUID(), null).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("location"));
    }
}
