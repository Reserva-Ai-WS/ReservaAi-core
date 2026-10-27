package br.com.reservaai.core.identity;

import java.util.UUID;

public record UserSummary(UUID id, String name, String email, String role) {
}
