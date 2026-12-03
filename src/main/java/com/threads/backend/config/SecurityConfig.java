
package com.threads.backend.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(401);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(
                                    "{\"status\":401,\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication is required\"}");
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(403);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(
                                    "{\"status\":403,\"code\":\"FORBIDDEN\",\"message\":\"Access is denied\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html")
                        .permitAll()
                        // Public customer registration and login
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customers/register",
                                "/api/customers/login")
                        .permitAll()
                        // Public admin login
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/admin/login")
                        .permitAll()
                        // Cashfree webhook - signature verification is handled by the webhook service
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/webhooks/cashfree")
                        .permitAll()
                        // Admin APIs
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Admin inventory management
                        .requestMatchers(
                                "/api/inventory",
                                "/api/inventory/**")
                        .hasRole("ADMIN")
                        // Uploaded product images
                        .requestMatchers(
                                HttpMethod.GET,
                                "/uploads/products/**")
                        .permitAll()
                        // Public product browsing
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products",
                                "/api/products/**")
                        .permitAll()
                        // Customer profile
                        .requestMatchers("/api/customers/me").hasRole("CUSTOMER")
                        // Customer cart
                        .requestMatchers(
                                "/api/cart",
                                "/api/cart/**")
                        .hasRole("CUSTOMER")
                        // Customer checkout and payment verification
                        .requestMatchers(
                                "/api/checkout",
                                "/api/checkout/**")
                        .hasRole("CUSTOMER")
                        // Customer orders
                        .requestMatchers(
                                "/api/orders",
                                "/api/orders/**")
                        .hasRole("CUSTOMER")
                        // Customer fit finder
                        .requestMatchers("/api/fit/**").hasRole("CUSTOMER")
                        // Deny all unconfigured endpoints
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    // Convert JWT role claims into Spring Security authorities.
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        return converter;
    }

    // CORS: only configured frontend origins may call the API.
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${threads.cors.allowed-origins:http://localhost:5173}")
            String allowedOrigins) {

        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "Accept"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
