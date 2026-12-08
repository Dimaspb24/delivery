package microarch.delivery.config;

import java.time.Duration;
import microarch.delivery.adapters.in.quartz.AssignOrdersJob;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {

    @Bean
    public JobDetail assignOrdersJobDetail() {
        return JobBuilder.newJob(AssignOrdersJob.class)
                .withIdentity("assignOrdersJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger assignOrdersTrigger(JobDetail assignOrdersJobDetail,
            @Value("${app.jobs.assign-orders.interval}") Duration interval) {
        long intervalMillis = interval.toMillis();
        if (intervalMillis < 1) {
            throw new IllegalArgumentException("app.jobs.assign-orders.interval must be at least 1ms");
        }

        return TriggerBuilder.newTrigger()
                .forJob(assignOrdersJobDetail)
                .withIdentity("assignOrdersTrigger")
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInMilliseconds(intervalMillis)
                        .repeatForever()
                        .withMisfireHandlingInstructionNextWithRemainingCount())
                .build();
    }
}
