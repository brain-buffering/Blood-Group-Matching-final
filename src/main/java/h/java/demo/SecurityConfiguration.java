package h.java.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Configuration
public class SecurityConfiguration {
    @Bean
    HospitalDirectory hospitalDirectory(
            @Value("${hospital.accounts:}") String accountsJson,
            @Value("${hospital.demo-usernames:victoria}") String demoUsernames,
            ObjectMapper objectMapper,
            Environment environment) {
        if (environment.acceptsProfiles(Profiles.of("local-demo"))) {
            return HospitalDirectory.fromDemoUsernames(demoUsernames);
        }
        return HospitalDirectory.fromAccountsJson(accountsJson, objectMapper);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService hospitalUserDetailsService(
            @Value("${hospital.accounts:}") String accountsJson,
            @Value("${hospital.demo-usernames:victoria}") String demoUsernames,
            @Value("${server.address:}") String serverAddress,
            @Value("${spring.datasource.url:}") String datasourceUrl,
            ObjectMapper objectMapper,
            PasswordEncoder passwordEncoder,
            Environment environment) {
        if (environment.acceptsProfiles(Profiles.of("local-demo"))) {
            if (!"127.0.0.1".equals(serverAddress) || !datasourceUrl.startsWith("jdbc:h2:mem:")) {
                throw new IllegalStateException("The local-demo profile requires localhost binding and an in-memory H2 database.");
            }
            return createDemoUsers(demoUsernames, passwordEncoder);
        }
        if (accountsJson.isBlank()) {
            throw new IllegalStateException("Configure HOSPITAL_ACCOUNTS_JSON with at least one hospital account before starting the application.");
        }
        Map<String, String> configuredAccounts;
        try {
            configuredAccounts = objectMapper.readValue(accountsJson, new TypeReference<>() {});
        } catch (JacksonException exception) {
            throw new IllegalStateException("HOSPITAL_ACCOUNTS_JSON must be a JSON object of hospital usernames and passwords.", exception);
        }
        if (configuredAccounts == null || configuredAccounts.isEmpty()) {
            throw new IllegalStateException("Configure at least one hospital account in HOSPITAL_ACCOUNTS_JSON.");
        }

        Map<String, UserDetails> users = new HashMap<>();
        Set<String> passwords = new HashSet<>();
                configuredAccounts.forEach((hospitalName, password) -> {
            if (hospitalName == null || hospitalName.isBlank() || password == null || password.isBlank() || password.length() < 8) {
                throw new IllegalStateException("Each hospital needs a name and a unique password of at least 8 characters.");
            }

            String username = hospitalName.trim().toLowerCase(Locale.ROOT);
            if (username.isEmpty() || users.containsKey(username) || !passwords.add(password)) {
                throw new IllegalStateException("Hospital usernames and passwords must be unique.");
            }
            if (password.equalsIgnoreCase(username + "@123")) {
                throw new IllegalStateException("Hospital passwords must not be derived from the hospital name.");
            }
            users.put(username, User.withUsername(username)
                    .password(passwordEncoder.encode(password))
                    .roles("HOSPITAL")
                    .build());
        });
        return new InMemoryUserDetailsManager(users.values());
    }

    private UserDetailsService createDemoUsers(String configuredUsernames, PasswordEncoder passwordEncoder) {
        Map<String, UserDetails> users = new HashMap<>();
        Arrays.stream(configuredUsernames.split(","))
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .filter(name -> !name.isEmpty())
                .forEach(username -> {
                    if (!username.matches("[a-z0-9][a-z0-9 -]{0,254}") || users.containsKey(username)) {
                        throw new IllegalStateException("Demo hospital usernames must be unique names containing only letters, numbers, spaces, and hyphens.");
                    }
                    users.put(username, User.withUsername(username)
                            .password(passwordEncoder.encode(username + "@123"))
                            .roles("HOSPITAL")
                            .build());
                });
        if (users.isEmpty()) {
            throw new IllegalStateException("Configure at least one HOSPITAL_DEMO_USERNAMES entry for local-demo.");
        }
        return new InMemoryUserDetailsManager(users.values());
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        RequestMatcher hospitalApi = request -> request.getServletPath().startsWith("/api/hospital/");

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(csrfRequestHandler)
                        .ignoringRequestMatchers("/api/donors", "/api/requests"))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/hospital-login.html", "/hospital-login.js", "/api/csrf", "/login", "/error").permitAll()
                        .requestMatchers("/hospital.html", "/api/hospital/**").authenticated()
                        .anyRequest().permitAll())
                .formLogin(form -> form
                        .loginPage("/hospital-login.html")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/hospital.html", true)
                        .failureUrl("/hospital-login.html?error"))
                .logout(logout -> logout
                        .logoutSuccessUrl("/hospital-login.html?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "XSRF-TOKEN"))
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                hospitalApi));

        return http.build();
    }
}
