package microarch.delivery.adapters.in.quartz;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.quartz.JobExecutionException;

class AssignOrdersJobTest {

    @Test
    void completesNormallyWhenNoCourierCanAcceptTheOrder() {
        var job = new AssignOrdersJob(() -> Result.failure(AssignOrderCommandHandler.Errors.noEligibleCourier()));

        assertThatCode(() -> job.execute(null)).doesNotThrowAnyException();
    }

    @Test
    void reportsUnexpectedAssignmentFailures() {
        var error = Error.of("unexpected.failure", "Unexpected assignment failure");
        var job = new AssignOrdersJob(() -> Result.failure(error));

        assertThatThrownBy(() -> job.execute(null))
                .isInstanceOf(JobExecutionException.class)
                .hasMessage(error.getMessage());
    }
}
