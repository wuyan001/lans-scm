package com.lans.scm.hycsync.config;

import com.lans.scm.hycsync.service.HycConfigService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;

/**
 * Dedicated high-priority chain for the Chanjet message callback. It matches exactly
 * {@code POST /integration/chanjet/ticket} and {@code GET /CHANJET_CHECK*.txt}, carries no
 * management JWT filter, no session and no CSRF. Everything else falls through to the existing
 * management chain, so {@code Constant.annos}, {@code SecurityConfig} and
 * {@code JwtAuthenticationTokenFilter} stay untouched.
 */
@Configuration
@EnableWebSecurity
public class HycCallbackSecurityConfig {
    public static final String CHECK_FILE_PATTERN = "/CHANJET_CHECK*.txt";
    public static final long MAX_CALLBACK_BODY_BYTES = 64 * 1024L;

    @Bean
    @Order(1)
    public SecurityFilterChain hycCallbackFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher(HycConfigService.TICKET_CALLBACK_PATH, CHECK_FILE_PATTERN)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, HycConfigService.TICKET_CALLBACK_PATH).permitAll()
                        .requestMatchers(HttpMethod.GET, CHECK_FILE_PATTERN).permitAll()
                        .anyRequest().denyAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(new HycCallbackSizeLimitFilter(MAX_CALLBACK_BODY_BYTES),
                        SecurityContextHolderFilter.class);
        return http.build();
    }
}
