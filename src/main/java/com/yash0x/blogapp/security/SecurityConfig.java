
package com.yash0x.blogapp.security;

import com.yash0x.blogapp.entity.User;
import com.yash0x.blogapp.repository.UserRepository;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Load authenticated users from the database.
    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return email -> {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() ->
                            new UsernameNotFoundException("User not found"));

            return org.springframework.security.core.userdetails.User
                    .withUsername(user.getEmail())
                    .password(user.getPassword())
                    .roles(user.getRole())
                    .build();
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http.authorizeHttpRequests(auth -> auth

                // Public pages and static resources.
                .requestMatchers(
                        "/login",
                        "/register",
                        "/error",
                        "/css/**",
                        "/js/**",
                        "/images/**"
                ).permitAll()

                // Creating and editing posts requires AUTHOR or ADMIN.
                .requestMatchers(
                        HttpMethod.GET,
                        "/newpost",
                        "/posts/new",
                        "/posts/*/edit"
                ).hasAnyRole("AUTHOR", "ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/newpost",
                        "/posts",
                        "/posts/*/update",
                        "/posts/*/delete",
                        "/posts/*/comments/*/update",
                        "/posts/*/comments/*/delete"
                ).hasAnyRole("AUTHOR", "ADMIN")

                // Public comment submission.
                .requestMatchers(
                        HttpMethod.POST,
                        "/posts/*/comments"
                ).permitAll()

                // Public blog reading.
                .requestMatchers(
                        HttpMethod.GET,
                        "/",
                        "/posts",
                        "/posts/**"
                ).permitAll()

                // User management is ADMIN only.
                .requestMatchers("/api/users/**").hasRole("ADMIN")

                // Public tag reading.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/tags",
                        "/api/tags/**"
                ).permitAll()

                // Tag creation, modification and deletion are ADMIN only.
                .requestMatchers("/api/tags/**").hasRole("ADMIN")

                // Public post reading.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/posts",
                        "/api/posts/**"
                ).permitAll()

                // Public comment reading and submission.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/comments",
                        "/api/comments/**"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/comments"
                ).permitAll()

                // Comment modification requires AUTHOR or ADMIN.
                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/comments/**"
                ).hasAnyRole("AUTHOR", "ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/comments/**"
                ).hasAnyRole("AUTHOR", "ADMIN")

                // Other post API operations require authentication.
                .requestMatchers("/api/posts/**").hasAnyRole("AUTHOR", "ADMIN")

                // Everything else requires authentication.
                .anyRequest().authenticated()
        );

        // Login configuration.
        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .defaultSuccessUrl("/", false)
                .failureUrl("/login?error")
                .permitAll()
        );

        // Logout configuration.
        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .permitAll()
        );

        // Keep CSRF protection enabled.
        return http.build();
    }
}
