package com.autocare.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName(null);

        RequestMatcher bearerTokenRequests = request -> {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            return header != null && header.startsWith("Bearer ");
        };

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfRequestHandler)
                        .ignoringRequestMatchers(
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/admin/login",
                                "/api/v1/auth/mechanic/login",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password",
                                "/api/v1/bookings/estimate",
                                "/api/v1/used-cars/estimate-price",
                                "/api/v1/knowledge/*/helpful",
                                "/api/v1/webhooks/**"
                        )
                        .ignoringRequestMatchers(bearerTokenRequests)
                )
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/health",
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/admin/login",
                                "/api/v1/auth/mechanic/login",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password",
                                "/api/v1/auth/csrf",
                                "/api/v1/public/**",
                                "/api/v1/departments",
                                "/api/v1/services",
                                "/api/v1/bookings/available-slots",
                                "/api/v1/bookings/estimate",
                                "/api/v1/products",
                                "/api/v1/products/**",
                                "/api/v1/reviews",
                                "/api/v1/used-cars/estimate-price",
                                "/api/v1/webhooks/**",
                                "/uploads/**",
                                "/error"
                        ).permitAll()
                        .requestMatchers("/api/v1/knowledge/submit").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/knowledge/*/helpful").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/knowledge", "/api/v1/knowledge/*").permitAll()
                        .requestMatchers("/api/v1/used-cars/me/**", "/api/v1/used-cars/favourites/**").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/used-cars", "/api/v1/used-cars/*").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/mechanic-qa/**").hasAnyRole("ADMIN", "MECHANIC")
                        .requestMatchers(
                                "/api/v1/mechanics/me/**",
                                "/api/v1/inspections/mechanic/**"
                        ).hasRole("MECHANIC")
                        .requestMatchers(
                                "/api/v1/customers/me/**",
                                "/api/v1/vehicles/me/**",
                                "/api/v1/bookings/me/**",
                                "/api/v1/jobcards/me/**",
                                "/api/v1/invoices/me/**",
                                "/api/v1/orders/**",
                                "/api/v1/wishlist/me/**",
                                "/api/v1/used-cars/**",
                                "/api/v1/inspections/me/**",
                                "/api/v1/roadside/me/**",
                                "/api/v1/damage-assessments/me/**",
                                "/api/v1/fuel-logs/me/**",
                                "/api/v1/maintenance-reminders/me/**",
                                "/api/v1/vehicle-documents/me/**",
                                "/api/v1/loyalty/me/**",
                                "/api/v1/ask-mechanic/me/**",
                                "/api/v1/payments/razorpay/**",
                                "/api/v1/reviews/me/**"
                        ).hasRole("CUSTOMER")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
