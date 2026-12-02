package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.entity.AttemptWindow;
import br.com.reservaai.core.identity.internal.auth.repository.AttemptWindowRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Database-backed {@link AttemptWindowStore}: the counters survive restarts and are shared by
 * every instance connected to the same database.
 *
 * @since v1.0
 */
@Component
class JpaAttemptWindowStore implements AttemptWindowStore {

    private final AttemptWindowRepository repository;

    JpaAttemptWindowStore(AttemptWindowRepository repository) {
        this.repository = repository;
    }

    @Override
    public Instant now() {
        return Instant.now();
    }

    @Override
    @Transactional(readOnly = true)
    public long remainingSeconds(String key, Instant now) {
        return repository.findById(key)
                .filter(counter -> counter.getBlockedUntil() != null && counter.getBlockedUntil().isAfter(now))
                .map(counter -> Math.max(1, Duration.between(now, counter.getBlockedUntil()).toSeconds()))
                .orElse(0L);
    }

    @Override
    @Transactional
    public void record(String key, int max, Instant now, Duration window) {
        repository.deleteExpired(now);
        AttemptWindow counter = findOrCreate(key, now, window);

        if (counter.getBlockedUntil() == null && counter.incrementAndGet() >= max) {
            counter.setBlockedUntil(now.plus(window));
        }

        repository.save(counter);
    }

    @Override
    @Transactional
    public boolean tryConsume(String key, int max, Instant now, Duration window) {
        repository.deleteExpired(now);
        AttemptWindow counter = findOrCreate(key, now, window);

        if (counter.getBlockedUntil() != null && counter.getBlockedUntil().isAfter(now)) {
            return false;
        }

        if (counter.incrementAndGet() >= max) {
            counter.setBlockedUntil(now.plus(window));
        }

        repository.save(counter);
        return true;
    }

    @Override
    @Transactional
    public void remove(String key) {
        repository.findById(key).ifPresent(repository::delete);
    }

    @Override
    @Transactional
    public void clear() {
        repository.deleteAllInBatch();
    }

    private AttemptWindow findOrCreate(String key, Instant now, Duration window) {
        AttemptWindow counter = repository.findById(key).orElse(null);
        if (counter == null) {
            counter = new AttemptWindow(key);
            counter.reset(now, window);
            return counter;
        }
        if (counter.isExpired(now)) {
            counter.reset(now, window);
        }
        return counter;
    }
}
