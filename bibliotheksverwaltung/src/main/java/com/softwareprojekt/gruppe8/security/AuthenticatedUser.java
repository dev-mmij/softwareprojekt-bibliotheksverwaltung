package com.softwareprojekt.gruppe8.security;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class AuthenticatedUser {

    private final UserRepository userRepository;
    private final AuthenticationContext authenticationContext;

    public AuthenticatedUser(
            AuthenticationContext authenticationContext,
            UserRepository userRepository
    ) {
        this.userRepository = userRepository;
        this.authenticationContext = authenticationContext;
    }

    @Transactional(readOnly = true)
    public Optional<User> get() {
        return authenticationContext
                .getAuthenticatedUser(UserDetails.class)
                .flatMap(userDetails ->
                        userRepository.findByEmailIgnoreCase(
                                userDetails.getUsername()
                        )
                );
    }

    public void logout() {
        authenticationContext.logout();
    }
}