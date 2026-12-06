package microarch.delivery.adapters.in.quartz;

import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import microarch.delivery.core.domain.services.OrderDispatchService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

@DisallowConcurrentExecution
public class AssignOrdersJob implements Job {

    private final AssignOrderCommandHandler handler;

    public AssignOrdersJob(AssignOrderCommandHandler handler) {
        this.handler = handler;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        var result = handler.handle();
        if (result.isSuccess()) {
            return;
        }

        var error = result.getError();
        if (error.equals(AssignOrderCommandHandler.Errors.noCreatedOrder())
                || error.equals(OrderDispatchService.Errors.noEligibleCourier())) {
            return;
        }

        throw new JobExecutionException(error.getMessage());
    }
}
