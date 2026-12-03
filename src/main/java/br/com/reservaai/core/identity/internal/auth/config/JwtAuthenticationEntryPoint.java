package br.com.reservaai.core.identity.internal.auth.config;

import br.com.reservaai.core.shared.ErrorResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Entry point used when a request reaches a protected endpoint without a
 * valid authentication (no token, expired token or unknown user).
 *
 * <p>It answers 401 Unauthorized instead of the Spring Security default 403,
 * so the client can tell that it must authenticate again.</p>
 *
 * @since v1.0
 * @author gabriel_behling
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /**
     * Writes an HTTP 401 response for the unauthenticated request.
     *
     * @param request               the request that lacks authentication
     * @param response              the response to be sent back to the client
     * @param authenticationException the exception raised by Spring Security
     * @throws IOException if the error response cannot be written
     */
    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authenticationException) throws IOException {

        ErrorResponses.write(response, HttpStatus.UNAUTHORIZED, "Não autorizado!",
                "Sua sessão expirou ou você não está conectado. Faça login novamente.",
                request.getRequestURI());
    }
}
