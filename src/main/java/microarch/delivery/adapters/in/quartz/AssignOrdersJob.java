package microarch.delivery.adapters.in.quartz;

import lombok.RequiredArgsConstructor;
import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import microarch.delivery.core.domain.services.OrderDispatchService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

@DisallowConcurrentExecution
@RequiredArgsConstructor
public class AssignOrdersJob implements Job {

    private final AssignOrderCommandHandler handler;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        var result = handler.handle();
        if (result.isSuccess()) {
            return;
        }

        var error = result.getError();
        var code = error.getCode();
        if (code.equals(AssignOrderCommandHandler.Errors.noCreatedOrder().getCode())
                || code.equals(OrderDispatchService.Errors.noEligibleCourier().getCode())) {
            return;
        }

        throw new JobExecutionException(error.getMessage());
    }
}
