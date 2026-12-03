package br.com.reservaai.core.identity.internal.auth;

import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.enums.Role;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * Adapts the {@link User} entity to the format used by Spring Security.
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
@RequiredArgsConstructor
public class UserDetailsImpl implements UserDetails {

    private final User user;

    /**
     * Returns the user's permissions based on their role.
     *
     * @return a list with the user's role
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    /**
     * Returns the user's encrypted password.
     *
     * @return the password hash
     */
    @Override
    public @Nullable String getPassword() {
        return user.getPasswordHash();
    }

    /**
     * Returns the user's email, used as the username.
     *
     * @return the user's email
     */
    @Override
    public String getUsername() {
        return user.getEmail();
    }

    /**
     * Tells whether the user still has the provisional password and must choose a new one.
     *
     * @return {@code true} if the password has to be changed before the user gets access
     */
    public boolean isPasswordChangeRequired() {
        return user.isMustChangePassword();
    }

    /**
     * Returns the user's role, which is used to define their access level.
     *
     * @return the user's role
     */
    public Role getRole() {
        return user.getRole();
    }
}
