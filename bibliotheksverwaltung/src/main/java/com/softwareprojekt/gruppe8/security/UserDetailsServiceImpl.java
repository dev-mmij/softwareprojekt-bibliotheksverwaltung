package com.softwareprojekt.gruppe8.security;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        String email = username == null
                ? ""
                : username.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Kein Benutzer mit dieser E-Mail-Adresse vorhanden."
                        )
                );

        if (user.getRolle() == null) {
            throw new UsernameNotFoundException(
                    "Für das Benutzerkonto ist keine Rolle hinterlegt."
            );
        }

        /*
         * accountNonLocked = !gesperrt. Spring Security weist den Login dann
         * mit einer LockedException ab und legt sie in die Session; die
         * LoginView liest sie dort aus und zeigt eine eigene Meldung.
         */
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getHashedPassword(),
                true,                    // enabled
                true,                    // accountNonExpired
                true,                    // credentialsNonExpired
                !user.isGesperrt(),      // accountNonLocked
                List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + user.getRolle().getName().name()
                        )
                )
        );
    }
}
