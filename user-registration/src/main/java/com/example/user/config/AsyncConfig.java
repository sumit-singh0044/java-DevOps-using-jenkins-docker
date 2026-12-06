package com.example.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.core.task.TaskDecorator;

@Configuration
public class AsyncConfig {

    // Copies the current trace context onto the @Async thread, so the call to
    // billing-service stays in the same trace as the original request.
    @Bean
    TaskDecorator contextPropagatingTaskDecorator() {
        return new ContextPropagatingTaskDecorator();
    }
}
