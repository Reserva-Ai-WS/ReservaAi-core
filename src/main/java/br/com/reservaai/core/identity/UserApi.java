package br.com.reservaai.core.identity;

import java.util.Optional;
import java.util.UUID;

public interface UserApi {
    Optional<UserSummary> findById(UUID id);
}
