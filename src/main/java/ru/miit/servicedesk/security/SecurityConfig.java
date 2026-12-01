package ru.miit.servicedesk.security;

import java.util.LinkedHashMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.access.RequestMatcherDelegatingAccessDeniedHandler;
import org.springframework.security.web.authentication.DelegatingAuthenticationEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JsonAuthenticationEntryPoint authenticationEntryPoint,
            JsonAccessDeniedHandler accessDeniedHandler,
            PrincipalRefreshFilter principalRefreshFilter
    ) throws Exception {
        RequestMatcher api = request -> request.getRequestURI()
                .startsWith(request.getContextPath() + "/api/");
        LoginUrlAuthenticationEntryPoint browserEntryPoint = new LoginUrlAuthenticationEntryPoint("/login");
        AccessDeniedHandlerImpl browserDeniedHandler = new AccessDeniedHandlerImpl();
        browserDeniedHandler.setErrorPage("/error");
        LinkedHashMap<RequestMatcher, AuthenticationEntryPoint> entryPoints = new LinkedHashMap<>();
        entryPoints.put(api, authenticationEntryPoint);
        DelegatingAuthenticationEntryPoint delegatingEntryPoint =
                new DelegatingAuthenticationEntryPoint(entryPoints);
        delegatingEntryPoint.setDefaultEntryPoint(browserEntryPoint);
        LinkedHashMap<RequestMatcher, AccessDeniedHandler> deniedHandlers = new LinkedHashMap<>();
        deniedHandlers.put(api, accessDeniedHandler);
        RequestMatcherDelegatingAccessDeniedHandler delegatingDeniedHandler =
                new RequestMatcherDelegatingAccessDeniedHandler(deniedHandlers, browserDeniedHandler);

        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login", "/error", "/css/**", "/js/**").permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(delegatingEntryPoint)
                        .accessDeniedHandler(delegatingDeniedHandler))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/requests", true)
                        .failureUrl("/login?error"))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .addFilterAfter(principalRefreshFilter, SecurityContextHolderFilter.class)
                .build();
    }
}
