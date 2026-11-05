package cdad.projet.recettecuisine.auth.config;

import cdad.projet.recettecuisine.auth.access.AccessTokenFilter;
import cdad.projet.recettecuisine.auth.access.AccessTokenService;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Spring Security + jeton d'accès Bearer ; aucune session HTTP ni HTTP Basic. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AuthProperties.class)
public class ApiSecurityConfig {
    private static final String[] DOCUMENTATION = {
            "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html"
    };
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public AuthenticationManager authenticationManager(PersonneUserDetailsService users, PasswordEncoder passwords) {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }

    @Bean
    public Clock authClock() { return Clock.systemUTC(); }

    @Bean
    public SecurityFilterChain apiChain(HttpSecurity http, AccessTokenService accessTokens, PersonneUserDetailsService users) throws Exception {
        return http.csrf(config -> config.disable()) // Bearer explicite ; routes à cookie protégées par AuthOriginFilter.
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(config -> config.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/me/", "/api/v1/consultations/**", "/api/v1/favoris/**",
                                "/api/v1/recettes/*/favori/").authenticated()
                        .requestMatchers(HttpMethod.GET, DOCUMENTATION).permitAll()
                        .requestMatchers(HttpMethod.HEAD, DOCUMENTATION).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/personnes/", "/api/v1/auth/login/",
                                "/api/v1/auth/refresh/", "/api/v1/auth/logout/").permitAll()
                        .anyRequest().authenticated())
                .logout(config -> config.disable())
                // Instances internes à cette chaîne : pas d'enregistrement servlet en doublon par Boot.
                .addFilterBefore(new AuthOriginFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new AccessTokenFilter(accessTokens, users), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(SecurityErrorHandlers.unauthenticated())
                        .accessDeniedHandler(SecurityErrorHandlers.forbidden()))
                .build();
    }
}
