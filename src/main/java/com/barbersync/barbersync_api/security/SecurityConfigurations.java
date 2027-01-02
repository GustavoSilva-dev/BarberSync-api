package com.barbersync.barbersync_api.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfigurations {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private SecurityFilter securityFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(req ->
                    req.requestMatchers(HttpMethod.POST, "/auth/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/health").permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                    .requestMatchers(HttpMethod.POST, "/usuarios").permitAll()
                    .requestMatchers(HttpMethod.GET, "/usuarios/authenticate-me").authenticated()
                    .requestMatchers(HttpMethod.GET, "/usuarios").hasAuthority("BS_ADMIN")
                    .requestMatchers(HttpMethod.GET, "/usuarios/*").authenticated()
                    .requestMatchers(HttpMethod.PUT, "/usuarios/*").authenticated()
                    .requestMatchers(HttpMethod.DELETE, "/usuarios/*").hasAuthority("BS_ADMIN")
                    .requestMatchers(HttpMethod.GET, "/barbearias/*/usuarios").hasAnyAuthority("BS_ADMIN", "ADMIN")
                    .requestMatchers(HttpMethod.POST, "/barbearias/*/usuarios").hasAnyAuthority("BS_ADMIN", "ADMIN")
                    .requestMatchers(HttpMethod.PUT, "/barbearias/*/usuarios/**").hasAnyAuthority("BS_ADMIN", "ADMIN")
                    .requestMatchers(HttpMethod.DELETE, "/barbearias/*/usuarios/**").hasAnyAuthority("BS_ADMIN", "ADMIN")
                    .requestMatchers(HttpMethod.POST, "/barbearias/*/servicos").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO")
                    .requestMatchers(HttpMethod.PUT, "/barbearias/*/servicos/**").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO")
                    .requestMatchers(HttpMethod.DELETE, "/barbearias/*/servicos/**").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO")
                    .requestMatchers(HttpMethod.PUT, "/barbearias/*/horarios").hasAnyAuthority("BS_ADMIN", "ADMIN")
                    .requestMatchers(HttpMethod.POST, "/barbearias").hasAuthority("BS_ADMIN")
                    .requestMatchers(HttpMethod.PUT, "/barbearias/*").hasAnyAuthority("BS_ADMIN", "ADMIN")
                    .requestMatchers(HttpMethod.DELETE, "/barbearias/*").hasAuthority("BS_ADMIN")
                    .requestMatchers(HttpMethod.POST, "/barbearias/*/agendamentos/admin-side").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO")
                    .requestMatchers(HttpMethod.POST, "/barbearias/*/agendamentos/client-side").authenticated()
                    .requestMatchers(HttpMethod.PATCH, "/barbearias/*/agendamentos/concluir/**").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO", "CLIENTE")
                    .requestMatchers(HttpMethod.PATCH, "/barbearias/*/agendamentos/cancelar/**").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO", "CLIENTE")
                    .requestMatchers(HttpMethod.DELETE, "/barbearias/*/agendamentos/**").hasAnyAuthority("BS_ADMIN", "ADMIN", "BARBEIRO")
                    .requestMatchers(HttpMethod.GET, "/barbearias/*/agendamentos").authenticated()
                    .requestMatchers(HttpMethod.GET, "/barbearias/**").permitAll()
                    .anyRequest().authenticated())
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Primary
    public AuthenticationManager authenticationManager(PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(authenticationService);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
}
