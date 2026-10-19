package br.com.reservaai.core.identity.auth.dto;

public record LoginUserDto(
        String username,
        String password
) {
}