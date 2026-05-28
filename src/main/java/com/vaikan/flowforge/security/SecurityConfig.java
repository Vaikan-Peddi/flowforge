package com.vaikan.flowforge.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        @Value("${flowforge.security.api-protection-enabled:false}") boolean apiProtectionEnabled
    ) throws Exception {
        http.csrf(csrf -> csrf.disable());
        http.httpBasic(Customizer.withDefaults());

        http.authorizeHttpRequests(auth -> {
            auth.requestMatchers(
                "/actuator/health/**",
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs/**"
            ).permitAll();
            if (apiProtectionEnabled) {
                auth.requestMatchers("/api/**").authenticated();
            } else {
                auth.requestMatchers("/api/**").permitAll();
            }
            auth.anyRequest().permitAll();
        });

        return http.build();
    }

    @Bean
    UserDetailsService users(
        @Value("${flowforge.security.user:admin}") String username,
        @Value("${flowforge.security.password:admin}") String password
    ) {
        return new InMemoryUserDetailsManager(
            User.withUsername(username)
                .password("{noop}" + password)
                .roles("ADMIN")
                .build()
        );
    }
}
