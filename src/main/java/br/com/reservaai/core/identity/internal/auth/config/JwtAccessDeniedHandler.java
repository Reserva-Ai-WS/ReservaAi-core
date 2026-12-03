package br.com.reservaai.core.identity.internal.auth.config;

import br.com.reservaai.core.shared.ErrorResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Answers HTTP 403 when an authenticated user does not have the role required by the endpoint.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Component
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    /**
     * Writes an HTTP 403 response for the request denied by the role rules.
     *
     * @param request               the request that was denied
     * @param response              the response to be sent back to the client
     * @param accessDeniedException the exception raised by Spring Security
     * @throws IOException if the error response cannot be written
     */
    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {

        ErrorResponses.write(response, HttpStatus.FORBIDDEN, "Acesso negado!",
                "Seu perfil não tem permissão para acessar este recurso.",
                request.getRequestURI());
    }
}