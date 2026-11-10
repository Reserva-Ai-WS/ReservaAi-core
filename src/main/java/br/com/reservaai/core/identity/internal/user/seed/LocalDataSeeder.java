package br.com.reservaai.core.identity.internal.user.seed;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Creates one test user per role when the application runs with the "local" profile.
 * Intended only for local development; never enable this profile in production.
 */
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataSeeder implements CommandLineRunner {

    private static final String DEFAULT_PASSWORD = "Senha@123";

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seed("ADM001", "Administrador", "admin@reservaai.local", Role.ADMIN);
        seed("WEG001", "Funcionário WEG", "weg@reservaai.local", Role.WEG);
        seed("MNG001", "Gestor", "gestor@reservaai.local", Role.MANAGEMENT);
        seed("SNI001", "Professor SENAI", "senai@reservaai.local", Role.SENAI);
    }

    private void seed(String registration, String name, String email, Role role) {
        if (repository.findByEmail(email).isPresent()) return;

        repository.save(User.builder()
                .registration(registration)
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(DEFAULT_PASSWORD))
                .role(role)
                .createdAt(LocalDateTime.now())
                .build());
    }
}