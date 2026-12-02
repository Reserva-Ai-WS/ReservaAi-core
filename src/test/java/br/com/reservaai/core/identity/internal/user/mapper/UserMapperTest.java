package br.com.reservaai.core.identity.internal.user.mapper;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests of {@link UserMapper}.
 */
class UserMapperTest {

    private final UserMapper mapper = new UserMapper();

    @Test
    @DisplayName("Should trim the registration, the name and the e-mail of the request")
    void shouldTrimFieldsWhenMappingTheRequest() {

        UserRequest request = new UserRequest(" 93001 ", " Fluxo Novo ", " fluxo.novo@senai.br ", Role.SENAI);

        User user = mapper.toEntity(request);

        assertEquals("93001", user.getRegistration());
        assertEquals("Fluxo Novo", user.getName());
        assertEquals("fluxo.novo@senai.br", user.getEmail());
    }
}
