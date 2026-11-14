package br.com.reservaai.core.identity;

import java.util.UUID;

/**
 * Published when a user is removed, so other modules can clean up what belonged to that user.
 *
 * @param userId the ID of the removed user
 */
public record UserRemovedEvent(UUID userId) {
}
