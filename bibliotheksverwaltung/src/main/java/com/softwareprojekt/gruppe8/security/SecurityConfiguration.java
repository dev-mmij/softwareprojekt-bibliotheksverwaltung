package com.softwareprojekt.gruppe8.security;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

import com.softwareprojekt.gruppe8.konto.views.LoginView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@EnableWebSecurity
@Configuration
public class SecurityConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain vaadinSecurityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository
    ) throws Exception {

        http.securityContext(context ->
                context.securityContextRepository(securityContextRepository)
        );

        http.authorizeHttpRequests(authorize ->
                authorize.requestMatchers("/images/*.png", "/*.css", "/images/**").permitAll()
        );
        http.authorizeHttpRequests(authorize ->
                authorize.requestMatchers("/icons/**").permitAll()
        );
        http.authorizeHttpRequests(authorize ->
                authorize.requestMatchers("/styles/**").permitAll()
        );

        // Icons from the line-awesome addon
        http.authorizeHttpRequests(authorize ->
                authorize.requestMatchers("/line-awesome/**").permitAll()
        );

        http.with(vaadin(), vaadin ->
                vaadin.loginView(LoginView.class)
        );

        return http.build();
    }
}
