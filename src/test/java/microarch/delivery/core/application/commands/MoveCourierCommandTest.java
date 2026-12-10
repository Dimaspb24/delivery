package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import libs.errs.GeneralErrors;
import org.junit.jupiter.api.Test;

class MoveCourierCommandTest {

    @Test
    void moveCourierRequiresACourierId() {
        assertThat(MoveCourierCommand.create(new UUID(0, 0), 1, 1).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("courierId"));
    }
}
