package br.com.reservaai.core.notification.internal.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the {@link MailProperties} of the notification module.
 *
 * @since v1.0
 */
@Configuration
@EnableConfigurationProperties(MailProperties.class)
class MailConfig {
}
