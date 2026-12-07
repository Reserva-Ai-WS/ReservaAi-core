package br.com.reservaai.core.shared;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables {@code @Async}, so e-mails are sent outside the request thread.
 * <p>
 * The executor is the one created by Spring Boot: with {@code spring.threads.virtual.enabled=true}
 * each task runs on a virtual thread, and {@code spring.task.execution.simple.concurrency-limit}
 * caps how many run at the same time.
 * </p>
 *
 * @since v1.0
 */
@Configuration
@EnableAsync
class AsyncConfig {
}
