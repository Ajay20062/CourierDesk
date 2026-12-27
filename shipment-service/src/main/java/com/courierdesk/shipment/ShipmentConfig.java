package com.courierdesk.shipment;

import com.courierdesk.courier.CourierRegistry;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration
public class ShipmentConfig {
    @Bean
    CourierRegistry couriers(@Value("${app.courier.url}") String url, @Value("${app.courier.api-key}") String key) {
        return CourierRegistry.standard(url, key);
    }

    /** TH-2: 100 rows x about 1.3 s of courier time / 10 workers = about 13 s. */
    @Bean
    ThreadPoolTaskExecutor bulkExecutor(@Value("${app.bulk.workers}") int workers,
                                        @Value("${app.bulk.queue-capacity}") int queue) {
        var pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(workers);
        pool.setMaxPoolSize(workers);
        pool.setQueueCapacity(queue);
        pool.setThreadNamePrefix("bulk-");
        pool.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        pool.setWaitForTasksToCompleteOnShutdown(true);
        pool.setAwaitTerminationSeconds(30);
        return pool;
    }

    /** Separate threads so a slow recovery run cannot stall the bulk dispatcher. */
    @Bean
    ThreadPoolTaskScheduler taskScheduler() {
        var scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(3);
        scheduler.setThreadNamePrefix("job-");
        return scheduler;
    }
}
