package br.com.reservaai.core.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration of the OpenAPI (Swagger UI) documentation.
 * <p>
 * Defines the API metadata and the JWT bearer security scheme used by the protected endpoints.
 * </p>
 *
 * @since v1.0
 * @author Luigi Barbieri Lombardo
 */
@Configuration
public class OpenApiConfig {

    /**
     * Builds the {@link OpenAPI} definition exposed by springdoc.
     *
     * @return the OpenAPI definition with the API info and the {@code bearerAuth} security scheme
     */
    @Bean
    public OpenAPI reservaAiOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("Reserva Aí - API Documentation")
                        .version("v1.0.0")
                        .description("""
                                Sistema web de reserva de salas do **CentroWEG** e empréstimo de equipamentos 
                                (**notebooks, tablets e fones de ouvido**) para as equipes **WEG** e **SENAI**.
                                
                                ### Fluxos Principais:
                                - **Reservas de Salas:** Solicitação por Instrutores SENAI (Aprovação: Gestor -> WEG) ou Equipes WEG/SENAI (Aprovação: WEG).
                                - **Empréstimo de Equipamentos:** Controle de entrega, devolução e rastreamento de posse.
                                
                                **Equipe de Desenvolvimento:**
                                - Enzo Venturi
                                - Gabriel Behling
                                - Luigi Barbieri Lombardo
                                - Murilo Heitor Joly
                                - Vinicius Zick
                                """)
                        .contact(new Contact()
                                .name("Equipe Reserva Aí - WEG / SENAI")
                                .email("luigi_lombardo@estudante.sesisenai.org.br" + "\n" +
                                        "enzo_venturi@estudante.sesisenai.org.br" + "\n" +
                                        "gabriel_behling@estudante.sesisenai.org.br" + "\n" +
                                        "murilo_joly@estudante.sesisenai.org.br" + "\n" +
                                        "vinicius_zick@estudante.sesisenai.org.br"))
                        .license(new License()
                                .name("Uso Exclusivo WEG / SENAI")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Insira o token JWT gerado após o login para autorizar as chamadas aos endpoints.")));
    }
}
