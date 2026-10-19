package br.com.reservaai.core.shared;

import java.time.LocalDateTime;

public record ErroResponse(
        Integer https,
        String error,
        String message,
        String path,
        LocalDateTime dateAndTime
) {
}
