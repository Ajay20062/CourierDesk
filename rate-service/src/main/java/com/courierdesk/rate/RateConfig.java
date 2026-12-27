package com.courierdesk.rate;

import com.courierdesk.courier.CourierRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class RateConfig {
    @Bean
    CourierRegistry couriers(@Value("${app.courier.url}") String url, @Value("${app.courier.api-key}") String key) {
        return CourierRegistry.standard(url, key);
    }

    /** TH-1: a dedicated pool. 30 threads = 10 comparisons at once x 3 couriers, all waiting on I/O. */
    @Bean
    ThreadPoolTaskExecutor quoteExecutor(@Value("${app.quote-pool-size}") int size) {
        var pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(size);
        pool.setMaxPoolSize(size);
        pool.setQueueCapacity(100);
        pool.setThreadNamePrefix("quote-");
        pool.setWaitForTasksToCompleteOnShutdown(true);
        pool.setAwaitTerminationSeconds(10);
        return pool;
    }
}
