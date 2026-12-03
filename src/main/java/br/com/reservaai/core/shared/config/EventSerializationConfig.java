package br.com.reservaai.core.shared.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the Jackson mapper used by Spring Modulith to serialize the domain
 * events stored in the event publication registry.
 * <p>
 * Modulith still relies on the classic {@code com.fasterxml.jackson} mapper, which
 * is not autoConfigured by Spring Boot and does not know the {@code java.time}
 * types by default. Without this bean, publishing an event that carries a date
 * (such as {@link br.com.reservaai.core.reservations.ReservationCancelledEvent})
 * fails while the publication is being recorded in the database.
 * </p>
 *
 * @since v1.0
 * @author gabriel_behling
 */
@Configuration
public class EventSerializationConfig {

    /**
     * Creates the classic Jackson mapper with the Java time module registered,
     * so events can carry {@link java.time.LocalDateTime} values.
     *
     * @return the mapper used to serialize the domain events
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
}
