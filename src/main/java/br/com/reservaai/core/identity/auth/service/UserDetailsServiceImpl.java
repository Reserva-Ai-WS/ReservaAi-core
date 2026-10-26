package br.com.reservaai.core.identity.auth.service;

import br.com.reservaai.core.identity.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.user.entity.User;
import br.com.reservaai.core.identity.user.repository.UserRepository;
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
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository userRepository;

    /**
     * Creates the service.
     *
     * @param userRepository the user repository
     */
    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Finds a user by email or registration number.
     *
     * @param username the user's email or registration number
     * @return the user details
     * @throws UsernameNotFoundException if the user is not found
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByEmailOrRegistration(username, username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado.")); // Corrigir
        return new UserDetailsImpl(user);
    }
}
