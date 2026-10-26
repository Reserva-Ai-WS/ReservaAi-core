package br.com.reservaai.core.identity.auth;

import br.com.reservaai.core.identity.user.entity.User;
import br.com.reservaai.core.identity.user.enums.Role;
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
public class UserDetailsImpl implements UserDetails {
    private final User user;

    /**
     * Creates the user details from a user.
     *
     * @param user the application user
     */
    public UserDetailsImpl (User user) {
        this.user = user;
    }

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
     * Returns the user's role, which is used to define their access level.
     *
     * @return the user's role
     */
    public Role getRole() {
        return user.getRole();
    }
}
