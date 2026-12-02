package br.com.reservaai.core.identity.internal.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;

/**
 * Fixed-window counter persisted so authentication rate limits survive restarts and are shared
 * between instances.
 *
 * @since v1.0
 */
@Entity
@Table(name = "attempt_window")
@Getter
@Setter
@NoArgsConstructor
public class AttemptWindow {

    @Id
    @Column(name = "window_key", nullable = false)
    private String key;

    @Column(nullable = false)
    private int count;

    @Column(name = "window_end", nullable = false)
    private Instant windowEnd;

    @Column(name = "blocked_until")
    private Instant blockedUntil;

    public AttemptWindow(String key) {
        this.key = key;
    }

    /**
     * Tells whether the current window or block has already finished.
     *
     * @param now the instant used for the comparison
     * @return {@code true} when the counter can be restarted
     */
    public boolean isExpired(Instant now) {
        Instant end = blockedUntil != null ? blockedUntil : windowEnd;
        return end == null || !end.isAfter(now);
    }

    /**
     * Restarts the counter for a new window.
     *
     * @param now    the instant the window starts
     * @param window the duration of the window
     */
    public void reset(Instant now, Duration window) {
        this.count = 0;
        this.windowEnd = now.plus(window);
        this.blockedUntil = null;
    }

    /**
     * Increments the attempt count of the current window.
     *
     * @return the new attempt count
     */
    public int incrementAndGet() {
        return ++count;
    }
}
