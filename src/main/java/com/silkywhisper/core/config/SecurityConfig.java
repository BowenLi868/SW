package com.silkywhisper.core.config;

import com.silkywhisper.core.security.JwtAuthenticationEntryPoint;
import com.silkywhisper.core.security.JwtAuthenticationFilter;
import com.silkywhisper.core.security.CustomUserDetailsService;
import com.silkywhisper.security.CustomOAuth2UserService;
import com.silkywhisper.security.OAuth2AuthenticationSuccessHandler;
import com.silkywhisper.security.OAuth2AuthenticationFailureHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security 6 Configuration for Silky Whisper Shop
 * Implements security measures for Ontario legal compliance and e-commerce protection
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomOAuth2UserService customOAuth2UserService;
    private final OAuth2AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler;
    private final OAuth2AuthenticationFailureHandler oauth2AuthenticationFailureHandler;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtAuthenticationEntryPoint))
            
            // OAuth2 Login Configuration
            .oauth2Login(oauth2 -> oauth2
                .userInfoEndpoint(userInfo -> userInfo.userService(customOAuth2UserService))
                .successHandler(oauth2AuthenticationSuccessHandler)
                .failureHandler(oauth2AuthenticationFailureHandler)
                .loginPage("/auth/login")
                .authorizationEndpoint(authorization -> authorization
                    .baseUri("/oauth2/authorization")
                )
                .redirectionEndpoint(redirection -> redirection
                    .baseUri("/oauth2/callback/*")
                )
            )
            
            .authorizeHttpRequests(auth -> auth
                // Public endpoints for age verification and legal compliance
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/compliance/**").permitAll()
                .requestMatchers("/api/age-verification/**").permitAll()
                
                // OAuth2 endpoints
                .requestMatchers("/oauth2/**").permitAll()
                .requestMatchers("/auth/login").permitAll()
                .requestMatchers("/auth/error").permitAll()
                .requestMatchers("/auth/compliance-required").permitAll()
                .requestMatchers("/auth/age-verification-required").permitAll()
                .requestMatchers("/welcome").permitAll()
                .requestMatchers("/cart/merge").permitAll()
                
                // Product catalog - public for SEO
                .requestMatchers("/api/products/public/**").permitAll()
                .requestMatchers("/api/categories/public/**").permitAll()
                .requestMatchers("/api/search/public/**").permitAll()
                
                // Health and monitoring
                .requestMatchers("/api/actuator/health").permitAll()
                .requestMatchers("/api/actuator/info").permitAll()
                .requestMatchers("/api/actuator/prometheus").permitAll()
                
                // API Documentation
                .requestMatchers("/api/v3/api-docs/**").permitAll()
                .requestMatchers("/api/swagger-ui/**").permitAll()
                .requestMatchers("/api/swagger-ui.html").permitAll()
                
                // Static resources
                .requestMatchers("/api/uploads/**").permitAll()
                .requestMatchers("/api/images/**").permitAll()
                
                // Payment webhooks
                .requestMatchers("/api/payments/webhooks/**").permitAll()
                
                // User endpoints - require authentication
                .requestMatchers("/api/users/**").authenticated()
                .requestMatchers("/api/profile/**").authenticated()
                .requestMatchers("/api/orders/**").authenticated()
                .requestMatchers("/api/cart/**").authenticated()
                .requestMatchers("/api/wishlist/**").authenticated()
                
                // Admin endpoints - require admin role
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/products/manage/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/orders/manage/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/users/manage/**").hasRole("ADMIN")
                .requestMatchers("/api/compliance/manage/**").hasRole("ADMIN")
                .requestMatchers("/api/analytics/**").hasAnyRole("ADMIN", "MANAGER")
                
                // Manager endpoints
                .requestMatchers("/api/inventory/**").hasAnyRole("ADMIN", "MANAGER", "INVENTORY")
                .requestMatchers("/api/shipping/**").hasAnyRole("ADMIN", "MANAGER", "SHIPPING")
                
                // Customer service endpoints
                .requestMatchers("/api/support/**").hasAnyRole("ADMIN", "MANAGER", "SUPPORT")
                
                // All other endpoints require authentication
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Allow specific origins (configured in application.yml)
        configuration.setAllowedOriginPatterns(List.of(
            "http://localhost:3000",
            "http://localhost:3001",
            "https://*.silkywhisper.ca",
            "https://silkywhisper.ca"
        ));
        
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        
        return source;
    }
}