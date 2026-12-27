package com.courierdesk.tracking;

import com.courierdesk.courier.CourierRegistry;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class TrackingConfig {
    @Bean
    CourierRegistry couriers(@Value("${app.courier.url}") String url, @Value("${app.courier.api-key}") String key) {
        return CourierRegistry.standard(url, key);
    }

    /** TH-3: 5 threads x 0.5 s per check = about 1,200 shipments in each 2-minute window. */
    @Bean
    ThreadPoolTaskExecutor trackingExecutor(@Value("${app.tracking-pool-size}") int size) {
        var pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(size);
        pool.setMaxPoolSize(size);
        pool.setQueueCapacity(500);
        pool.setThreadNamePrefix("track-");
        pool.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        pool.setWaitForTasksToCompleteOnShutdown(true);
        pool.setAwaitTerminationSeconds(20);
        return pool;
    }
}
