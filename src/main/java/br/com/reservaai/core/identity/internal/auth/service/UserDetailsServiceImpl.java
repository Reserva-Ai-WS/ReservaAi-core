package br.com.reservaai.core.identity.internal.auth.service;

import org.springframework.security.access.prepost.PreAuthorize;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Service that loads the user from the database for Spring Security.
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Finds a user by email or registration number.
     *
     * @param username the user's email or registration number
     * @return the user details
     * @throws UsernameNotFoundException if the user is not found
     */
    @PreAuthorize("permitAll()")
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByEmailOrRegistration(username, username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado.")); // Corrigir
        return new UserDetailsImpl(user);
    }
}
