package br.com.reservaai.core.shared;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables {@code @Async}, so e-mails are sent outside the request thread.
 *
 * @since v1.0
 */
@Configuration
@EnableAsync
class AsyncConfig {
}
