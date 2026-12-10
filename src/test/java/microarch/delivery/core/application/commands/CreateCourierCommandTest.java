package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;

import libs.errs.GeneralErrors;
import org.junit.jupiter.api.Test;

class CreateCourierCommandTest {

    @Test
    void createCourierRequiresName() {
        assertThat(CreateCourierCommand.create(" ").getError()).isEqualTo(GeneralErrors.valueIsRequired("name"));
    }
}
