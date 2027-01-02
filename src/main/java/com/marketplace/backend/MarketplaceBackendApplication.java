package com.marketplace.backend;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.repository.query.Param;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.userdetails.User;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.stereotype.Service;

import org.springframework.web.bind.annotation.*;

import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


// ============================================================
// MAIN APPLICATION
// ============================================================

@SpringBootApplication
@EnableJpaRepositories(considerNestedRepositories = true)
public class MarketplaceBackendApplication {

    public static void main(String[] args) {
        org.springframework.boot.SpringApplication.run(
                MarketplaceBackendApplication.class,
                args
        );
    }

    @jakarta.annotation.PostConstruct
    public void init() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
    }


    // ========================================================
    // USER ROLES
    // ========================================================

    public enum Role {
        CUSTOMER,
        CONTRACTOR,
        MATERIAL_SELLER,
        PROFESSIONAL,
        SELLER,
        SERVICE_PROVIDER
    }


    // ========================================================
    // USER ENTITY
    // ========================================================

    @Entity(name = "MarketplaceUser")
    @Table(name = "users")
    public static class MarketplaceUser {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        @Column(name = "user_id")
        private Long id;

        @Column(nullable = false, length = 100)
        private String name;

        @Column(unique = true, length = 100)
        private String username;

        @Column(nullable = false, unique = true, length = 150)
        private String email;

        @Column(length = 20)
        private String phone;

        @Column(length = 150)
        private String location;

        @Column(nullable = false, length = 100)
        private String passwordHash;

        @Column(name = "password", nullable = false, length = 255)
        private String legacyPassword;

        @Column(length = 500)
        private String profilePhotoUrl;

        @ElementCollection(fetch = FetchType.EAGER)
        @CollectionTable(
                name = "user_roles",
                joinColumns = @JoinColumn(name = "user_id")
        )
        @Column(name = "role", length = 50, nullable = false)
        @Enumerated(EnumType.STRING)
        private Set<Role> roles = new HashSet<>();

        @Column(nullable = false)
        private boolean enabled = true;

        @Column(nullable = false)
        private LocalDateTime createdAt;

        @PrePersist
        public void onCreate() {
            createdAt = LocalDateTime.now();
        }

        @Column(name = "email_verified", nullable = false)
        private boolean emailVerified = false;

        @Column(name = "email_verified_at")
        private LocalDateTime emailVerifiedAt;

        @Column(name = "phone_verified", nullable = false)
        private boolean phoneVerified = false;

        @Column(name = "phone_verified_at")
        private LocalDateTime phoneVerifiedAt;

        @Column(name = "password_updated_at")
        private LocalDateTime passwordUpdatedAt;

        @Column(name = "is_deleted", nullable = false)
        private boolean deleted = false;

        @Column(name = "deleted_at")
        private LocalDateTime deletedAt;

        @Column(name = "deactivated_at")
        private LocalDateTime deactivatedAt;

        @Column(name = "deletion_auth_token", length = 100)
        private String deletionAuthToken;

        @Column(name = "deletion_auth_expiry")
        private LocalDateTime deletionAuthExpiry;

        @Column(name = "title", length = 150)
        private String title;

        @Column(name = "pincode", length = 20)
        private String pincode;

        @Column(name = "bio", columnDefinition = "TEXT")
        private String bio;

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public String getLocation() { return location; }
        public String getPasswordHash() { return passwordHash; }
        public String getProfilePhotoUrl() { return profilePhotoUrl; }
        public Set<Role> getRoles() { return roles; }
        public boolean isEnabled() { return enabled; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public boolean isEmailVerified() { return emailVerified; }
        public LocalDateTime getEmailVerifiedAt() { return emailVerifiedAt; }
        public boolean isPhoneVerified() { return phoneVerified; }
        public LocalDateTime getPhoneVerifiedAt() { return phoneVerifiedAt; }
        public LocalDateTime getPasswordUpdatedAt() { return passwordUpdatedAt; }
        public boolean isDeleted() { return deleted; }
        public LocalDateTime getDeletedAt() { return deletedAt; }
        public LocalDateTime getDeactivatedAt() { return deactivatedAt; }
        public String getDeletionAuthToken() { return deletionAuthToken; }
        public LocalDateTime getDeletionAuthExpiry() { return deletionAuthExpiry; }
        public String getTitle() { return title; }
        public String getPincode() { return pincode; }
        public String getBio() { return bio; }

        public void setName(String name) { this.name = name; }
        public void setUsername(String username) { this.username = username; }
        public void setEmail(String email) { this.email = email; }
        public void setPhone(String phone) { this.phone = phone; }
        public void setLocation(String location) { this.location = location; }
        public void setPasswordHash(String passwordHash) {
            this.passwordHash = passwordHash;
            this.legacyPassword = passwordHash;
        }
        public void setProfilePhotoUrl(String profilePhotoUrl) { this.profilePhotoUrl = profilePhotoUrl; }
        public void setRoles(Set<Role> roles) { this.roles = roles; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
        public void setEmailVerifiedAt(LocalDateTime emailVerifiedAt) { this.emailVerifiedAt = emailVerifiedAt; }
        public void setPhoneVerified(boolean phoneVerified) { this.phoneVerified = phoneVerified; }
        public void setPhoneVerifiedAt(LocalDateTime phoneVerifiedAt) { this.phoneVerifiedAt = phoneVerifiedAt; }
        public void setPasswordUpdatedAt(LocalDateTime passwordUpdatedAt) { this.passwordUpdatedAt = passwordUpdatedAt; }
        public void setDeleted(boolean deleted) { this.deleted = deleted; }
        public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
        public void setDeactivatedAt(LocalDateTime deactivatedAt) { this.deactivatedAt = deactivatedAt; }
        public void setDeletionAuthToken(String deletionAuthToken) { this.deletionAuthToken = deletionAuthToken; }
        public void setDeletionAuthExpiry(LocalDateTime deletionAuthExpiry) { this.deletionAuthExpiry = deletionAuthExpiry; }
        public void setTitle(String title) { this.title = title; }
        public void setPincode(String pincode) { this.pincode = pincode; }
        public void setBio(String bio) { this.bio = bio; }
    }


    // ========================================================
    // USER REPOSITORY
    // ========================================================

    public interface UserRepository extends JpaRepository<MarketplaceUser, Long> {
        Optional<MarketplaceUser> findByUsername(String username);
        Optional<MarketplaceUser> findByEmail(String email);
        Optional<MarketplaceUser> findByEmailIgnoreCase(String email);
        boolean existsByUsername(String username);
        boolean existsByEmail(String email);
        boolean existsByEmailIgnoreCase(String email);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT u FROM MarketplaceUser u WHERE u.id = :id")
        Optional<MarketplaceUser> findByIdForUpdate(@Param("id") Long id);

        @Modifying(clearAutomatically = true)
        @Query("UPDATE MarketplaceUser u SET u.deletionAuthToken = NULL, u.deletionAuthExpiry = NULL " +
               "WHERE u.id = :userId AND u.deletionAuthToken = :ticket AND u.deletionAuthExpiry > :now " +
               "AND u.deleted = false AND u.enabled = true")
        int consumeDeletionTicket(
                @Param("userId") Long userId,
                @Param("ticket") String ticket,
                @Param("now") LocalDateTime now
        );
    }


    // ========================================================
    // REGISTER REQUEST
    // ========================================================

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RegisterRequest(
            @NotBlank(message = "Name is required") @Size(max = 100) String name,
            String username,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") @Size(max = 150) String email,
            String phone,
            String location,
            @NotBlank(message = "Password is required") @Size(min = 1, max = 100) String password,
            String role,
            String category
    ) {}


    // ========================================================
    // LOGIN REQUEST
    // ========================================================

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Password is required") String password,
            String role
    ) {}


    // ========================================================
    // AUTH RESPONSE
    // ========================================================

    public record AuthResponse(
            String token,
            String tokenType,
            String username,
            String name,
            String email,
            String phone,
            String location,
            Set<String> roles,
            boolean emailVerified,
            boolean phoneVerified
    ) {
        public AuthResponse(
                String token,
                String tokenType,
                String username,
                String name,
                String email,
                String phone,
                String location,
                Set<String> roles
        ) {
            this(token, tokenType, username, name, email, phone, location, roles, false, false);
        }
    }


    // ========================================================
    // JWT SERVICE
    // ========================================================

    @Service
    public static class JwtService {
        private static final String KNOWN_PLACEHOLDER_SECRET =
                "CHANGE_THIS_TO_A_LONG_RANDOM_SECRET_KEY_AT_LEAST_32_CHARACTERS";
        private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(JwtService.class);

        private final SecretKey key;
        private final long expiration;

        public JwtService(String secret, long expiration) {
            this(null, secret, expiration);
        }

        @org.springframework.beans.factory.annotation.Autowired
        public JwtService(
                org.springframework.core.env.Environment environment,
                @Value("${app.jwt.secret:}") String secret,
                @Value("${app.jwt.expiration-ms}") long expiration
        ) {
            String effectiveSecret = resolveValidatedSecret(environment, secret);
            this.key = Keys.hmacShaKeyFor(effectiveSecret.getBytes(StandardCharsets.UTF_8));
            this.expiration = expiration;
        }

        private static String resolveValidatedSecret(
                org.springframework.core.env.Environment environment,
                String secret
        ) {
            String trimmed = secret != null ? secret.trim() : "";
            boolean invalid = trimmed.isEmpty()
                    || trimmed.length() < 32
                    || KNOWN_PLACEHOLDER_SECRET.equals(trimmed);

            if (!invalid) {
                return trimmed;
            }

            if (isExplicitLocalOrDevWithoutRender(environment)) {
                byte[] ephemeralBytes = new byte[32];
                new java.security.SecureRandom().nextBytes(ephemeralBytes);
                log.warn("[JwtService] JWT secret is missing or invalid in explicit dev/local profile. Generated ephemeral in-memory secret for local development only.");
                return java.util.Base64.getEncoder().encodeToString(ephemeralBytes);
            }

            throw new IllegalStateException(
                    "FATAL: JWT secret (app.jwt.secret / JWT_SECRET / APP_JWT_SECRET) must be configured with at least 32 characters and must not use a placeholder value."
            );
        }

        private static boolean isExplicitLocalOrDevWithoutRender(org.springframework.core.env.Environment environment) {
            String renderFlag = System.getenv("RENDER");
            if (renderFlag != null && !renderFlag.isBlank()) {
                return false;
            }

            Set<String> profiles = new HashSet<>();
            if (environment != null) {
                for (String p : environment.getActiveProfiles()) {
                    if (p != null && !p.isBlank()) {
                        profiles.add(p.trim().toLowerCase());
                    }
                }
            }
            String sysProp = System.getProperty("spring.profiles.active");
            if (sysProp != null && !sysProp.isBlank()) {
                for (String p : sysProp.split(",")) {
                    if (!p.isBlank()) {
                        profiles.add(p.trim().toLowerCase());
                    }
                }
            }
            String envProfile = System.getenv("SPRING_PROFILES_ACTIVE");
            if (envProfile != null && !envProfile.isBlank()) {
                for (String p : envProfile.split(",")) {
                    if (!p.isBlank()) {
                        profiles.add(p.trim().toLowerCase());
                    }
                }
            }

            if (profiles.isEmpty() || profiles.contains("prod") || profiles.contains("production")) {
                return false;
            }

            return profiles.contains("dev") || profiles.contains("local");
        }

        public String createToken(UserDetails user) {
            Date now = new Date();
            Date expiry = new Date(now.getTime() + expiration);
            java.util.List<String> roles = user.getAuthorities().stream()
                    .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                    .filter(a -> a != null && !a.isBlank())
                    .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                    .distinct()
                    .collect(Collectors.toList());

            return Jwts.builder()
                    .subject(user.getUsername())
                    .claim("roles", roles)
                    .issuedAt(now)
                    .expiration(expiry)
                    .signWith(key)
                    .compact();
        }

        public String extractUsername(String token) {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
        }

        public java.util.List<String> extractRoles(String token) {
            Object raw = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .get("roles");
            if (raw instanceof java.util.Collection<?> collection) {
                return collection.stream()
                        .filter(java.util.Objects::nonNull)
                        .map(Object::toString)
                        .map(s -> s.trim().toUpperCase())
                        .map(s -> s.startsWith("ROLE_") ? s.substring(5) : s)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());
            }
            return null;
        }

        public boolean isValid(String token, UserDetails user) {
            try {
                var claims = Jwts.parser()
                        .verifyWith(key)
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                boolean basicValid = claims.getSubject().equals(user.getUsername())
                        && claims.getExpiration().after(new Date())
                        && user.isEnabled();
                if (!basicValid) {
                    return false;
                }

                // If the token embeds a roles claim, verify every claimed role matches
                // the user's current trusted database-backed authorities.
                // Tokens issued before this claim was introduced (roles == null) remain
                // valid until expiration and still derive authorities exclusively from DB.
                Object rawRoles = claims.get("roles");
                if (rawRoles != null) {
                    if (!(rawRoles instanceof java.util.Collection<?> claimedCollection) || claimedCollection.isEmpty()) {
                        return false;
                    }
                    Set<String> dbRoles = user.getAuthorities().stream()
                            .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                            .filter(java.util.Objects::nonNull)
                            .map(a -> a.toUpperCase())
                            .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                            .collect(Collectors.toSet());
                    Set<String> claimedRoles = claimedCollection.stream()
                            .filter(java.util.Objects::nonNull)
                            .map(Object::toString)
                            .map(s -> s.trim().toUpperCase())
                            .map(s -> s.startsWith("ROLE_") ? s.substring(5) : s)
                            .collect(Collectors.toSet());
                    if (claimedRoles.isEmpty() || !dbRoles.equals(claimedRoles)) {
                        return false;
                    }
                }

                if (user instanceof CustomUserDetails customUser) {
                    LocalDateTime pwdUpdatedAt = customUser.getPasswordUpdatedAt();
                    if (pwdUpdatedAt != null) {
                        Date issuedAt = claims.getIssuedAt();
                        if (issuedAt != null) {
                            long pwdUpdatedEpochMillis = pwdUpdatedAt
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toInstant()
                                    .toEpochMilli();
                            if (issuedAt.getTime() < pwdUpdatedEpochMillis - 1000) {
                                return false;
                            }
                        }
                    }
                }

                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }


    // ========================================================
    // CUSTOM USER DETAILS & USER DETAILS SERVICE
    // ========================================================

    public static class CustomUserDetails extends User {
        private final Long userId;
        private final LocalDateTime passwordUpdatedAt;

        public CustomUserDetails(
                Long userId,
                String username,
                String password,
                boolean enabled,
                java.util.Collection<? extends org.springframework.security.core.GrantedAuthority> authorities,
                LocalDateTime passwordUpdatedAt
        ) {
            super(username, password, enabled, true, true, true, authorities);
            this.userId = userId;
            this.passwordUpdatedAt = passwordUpdatedAt;
        }

        public Long getUserId() { return userId; }
        public LocalDateTime getPasswordUpdatedAt() { return passwordUpdatedAt; }
    }

    @Service
    public static class CustomUserDetailsService implements UserDetailsService {
        private final UserRepository repository;

        public CustomUserDetailsService(UserRepository repository) {
            this.repository = repository;
        }

        @Override
        public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
            MarketplaceUser user = repository.findByEmail(email)
                    .or(() -> repository.findByEmailIgnoreCase(email))
                    .orElseGet(() -> repository.findByUsername(email)
                            .orElseThrow(() -> new UsernameNotFoundException("Please sign up first, then login.")));

            if (user.isDeleted()) {
                throw new UsernameNotFoundException("This account has been permanently deleted.");
            }

            java.util.List<org.springframework.security.core.GrantedAuthority> authorities = user.getRoles()
                    .stream()
                    .map(r -> new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + r.name()))
                    .collect(Collectors.toList());

            return new CustomUserDetails(
                    user.getId(),
                    user.getEmail(),
                    user.getPasswordHash(),
                    user.isEnabled(),
                    authorities,
                    user.getPasswordUpdatedAt()
            );
        }
    }


    // ========================================================
    // JWT FILTER
    // ========================================================

    @Service
    public static class JwtAuthenticationFilter extends OncePerRequestFilter {
        private final JwtService jwtService;
        private final UserDetailsService userDetailsService;

        public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
            this.jwtService = jwtService;
            this.userDetailsService = userDetailsService;
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest request,
                HttpServletResponse response,
                FilterChain filterChain
        ) throws ServletException, IOException {
            String authorizationHeader = request.getHeader("Authorization");

            if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            try {
                String token = authorizationHeader.substring(7).trim();
                if (token.startsWith("Bearer ")) {
                    token = token.substring(7).trim();
                }
                if (token.startsWith("\"") && token.endsWith("\"")) {
                    token = token.substring(1, token.length() - 1).trim();
                }
                if (token.startsWith("'") && token.endsWith("'")) {
                    token = token.substring(1, token.length() - 1).trim();
                }
                String email = jwtService.extractUsername(token);

                if (org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication() == null) {

                    UserDetails user = userDetailsService.loadUserByUsername(email);

                    if (jwtService.isValid(token, user)) {
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        user,
                                        null,
                                        user.getAuthorities()
                                );

                        org.springframework.security.core.context.SecurityContextHolder
                                .getContext().setAuthentication(authentication);
                    }
                }
            } catch (Exception ignored) {}

            filterChain.doFilter(request, response);
        }
    }


    // ========================================================
    // SECURITY CONFIGURATION
    // ========================================================

    @Configuration
    public static class SecurityConfig {
        private final JwtAuthenticationFilter jwtFilter;
        private final UserDetailsService userDetailsService;

        public SecurityConfig(JwtAuthenticationFilter jwtFilter, UserDetailsService userDetailsService) {
            this.jwtFilter = jwtFilter;
            this.userDetailsService = userDetailsService;
        }

        @Bean
        public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

        @Bean
        public AuthenticationProvider authenticationProvider() {
            DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
            provider.setUserDetailsService(userDetailsService);
            provider.setPasswordEncoder(passwordEncoder());
            return provider;
        }

        @Bean
        public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
            return configuration.getAuthenticationManager();
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
            return http
                    .csrf(csrf -> csrf.disable())
                    .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                    .sessionManagement(session ->
                            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                    )
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(
                                    "/",
                                    "/index.html",
                                    "/*.html",
                                    "/*.js",
                                    "/*.css",
                                    "/*.png",
                                    "/*.jpg",
                                    "/*.jpeg",
                                    "/*.svg",
                                    "/*.ico",
                                    "/*.mp4",
                                    "/*.json",
                                    "/*.woff",
                                    "/*.woff2",
                                    "/*.ttf",
                                    "/customer dashboard.html", "/customer%20dashboard.html",
                                    "/customer projects.html", "/customer%20projects.html",
                                    "/create project.html", "/create%20project.html",
                                    "/dashborad.html", "/contactor.html", "/my-bids.html",
                                    "/website script.js", "/website%20script.js",
                                    "/website style.css", "/website%20style.css",
                                    "/cudashboard script.js", "/cudashboard%20script.js",
                                    "/cudashboard style.css", "/cudashboard%20style.css",
                                    "/cuprojects script.js", "/cuprojects%20script.js",
                                    "/cuprojects style.css", "/cuprojects%20style.css",
                                    "/createproject script.js", "/createproject%20script.js",
                                    "/createproject style.css", "/createproject%20style.css",
                                    "/my-bids.js", "/my-bids.css",
                                    "/animation.js", "/animation.css",
                                    "/layout.js", "/layout.css",
                                    "/styles.css",
                                    "/about build bid video.mp4", "/about%20build%20bid%20video.mp4",
                                    "/hero-building.jpg",
                                    "/logo.png",
                                    "/buy material.html", "/buy%20material.html",
                                    "/buy material.css", "/buy%20material.css",
                                    "/buy material.js", "/buy%20material.js",
                                    "/direct-buy-material.html",
                                    "/direct-buy-material.css",
                                    "/direct-buy-material.js",
                                    "/buy-material-select.html",
                                    "/my-requests.html",
                                    "/my-requests.css",
                                    "/my-requests.js",
                                    "/my-orders.html",
                                    "/my-orders.js",
                                    "/customer-requests.html"
                            ).permitAll()
                            .requestMatchers("/api/auth/**", "/api/health", "/error", "/api/public/**", "/api/verification/public/**").permitAll()
                            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/direct-buy/materials").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/direct-buy/matching-sellers").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/customer/projects/create", "/api/projects/create").authenticated()
                            .requestMatchers(HttpMethod.GET, "/api/customer/projects", "/api/customer/projects/**").authenticated()
                            .requestMatchers("/api/customer/my-requests", "/api/customer/requests",
                                             "/api/contractor/my-requests", "/api/contractor/requests",
                                             "/api/professional/my-requests", "/api/professional/requests").authenticated()
                            .requestMatchers(HttpMethod.GET, "/api/projects", "/api/projects/**").permitAll()
                            .requestMatchers("/api/customer/hiring/**").permitAll()
                            .requestMatchers("/api/customer/profile", "/api/customer/profile/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/customer/security", "/api/customer/security/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/customer/preferences", "/api/customer/preferences/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/customer/saved-locations", "/api/customer/saved-locations/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/security", "/api/security/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/customer/account", "/api/customer/account/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/customer/download-data", "/api/customer/download-data/**").hasRole("CUSTOMER")
                            .requestMatchers("/api/professional/profile", "/api/professional/profile/**").hasAnyRole("PROFESSIONAL", "SERVICE_PROVIDER")
                            .requestMatchers("/api/professional/security", "/api/professional/security/**").hasAnyRole("PROFESSIONAL", "SERVICE_PROVIDER")
                            .requestMatchers("/api/professional/activity", "/api/professional/activity/**").hasAnyRole("PROFESSIONAL", "SERVICE_PROVIDER")
                            .requestMatchers("/api/professional/account", "/api/professional/account/**").hasAnyRole("PROFESSIONAL", "SERVICE_PROVIDER")
                            .requestMatchers("/api/contractor/**").hasRole("CONTRACTOR")
                            .requestMatchers(HttpMethod.POST, "/api/seller/materials/calculate-transportation").authenticated()
                            .requestMatchers("/api/seller/materials", "/api/seller/materials/**").hasAnyRole("MATERIAL_SELLER", "SELLER")
                            .requestMatchers(HttpMethod.GET, "/api/material-orders/seller").hasAnyRole("MATERIAL_SELLER", "SELLER")
                            .requestMatchers("/api/verification/**").authenticated()
                            .anyRequest().authenticated()
                    )
                    .authenticationProvider(authenticationProvider())
                    .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                    .build();
        }

        @Bean
        public org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource() {
            org.springframework.web.cors.CorsConfiguration configuration =
                    new org.springframework.web.cors.CorsConfiguration();

            configuration.setAllowedOriginPatterns(java.util.List.of(
                    "https://buildbid-ap3j.onrender.com",
                    "https://*.onrender.com",
                    "https://om-kumar-pandey.github.io",
                    "https://*.github.io",
                    "http://localhost:*",
                    "http://127.0.0.1:*",
                    "http://localhost",
                    "http://127.0.0.1"
            ));
            configuration.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
            configuration.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Accept", "X-Requested-With", "Origin"));
            configuration.setAllowCredentials(false);

            org.springframework.web.cors.UrlBasedCorsConfigurationSource source =
                    new org.springframework.web.cors.UrlBasedCorsConfigurationSource();

            source.registerCorsConfiguration("/**", configuration);
            return source;
        }
    }


    // ========================================================
    // AUTH SERVICE (STRICT FOUR-ROLE REGISTRATION & LOGIN)
    // ========================================================

    @Service
    public static class AuthService {
        private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthService.class);
        private final UserRepository repository;
        private final PasswordEncoder passwordEncoder;
        private final AuthenticationManager authenticationManager;
        private final JwtService jwtService;
        private final VerificationService verificationService;

        public AuthService(
                UserRepository repository,
                PasswordEncoder passwordEncoder,
                AuthenticationManager authenticationManager,
                JwtService jwtService,
                @org.springframework.context.annotation.Lazy VerificationService verificationService
        ) {
            this.repository = repository;
            this.passwordEncoder = passwordEncoder;
            this.authenticationManager = authenticationManager;
            this.jwtService = jwtService;
            this.verificationService = verificationService;
        }

        @org.springframework.transaction.annotation.Transactional
        public AuthResponse register(RegisterRequest request) {
            String email = request.email().trim().toLowerCase();

            // Strict validation against the four canonical BuildBid roles BEFORE writing any row
            Role role = parseCanonicalRole(request.role(), true);

            // STRICT GLOBAL ONE EMAIL = ONE BUILDBID ACCOUNT CHECK ACROSS ALL ROLES
            if (repository.existsByEmail(email) || repository.existsByEmailIgnoreCase(email)) {
                throw new IllegalArgumentException("This email already exists. Try another email.");
            }

            String username = (request.username() != null && !request.username().isBlank())
                    ? request.username().trim()
                    : email.split("@")[0] + "_" + (System.currentTimeMillis() % 10000);

            if (repository.existsByUsername(username)) {
                throw new IllegalArgumentException("Username already exists. Please choose a different username.");
            }

            Set<Role> roles = new HashSet<>();
            roles.add(role);

            String phone = request.phone() != null ? request.phone().trim() : null;
            if (phone != null && phone.length() > 20) {
                phone = phone.substring(0, 20);
            }

            String location = request.location() != null ? request.location().trim() : null;
            if (location != null && location.length() > 150) {
                location = location.substring(0, 150);
            }

            MarketplaceUser user = new MarketplaceUser();
            user.setName(request.name().trim());
            user.setUsername(username);
            user.setEmail(email);
            user.setPhone(phone);
            user.setLocation(location);
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user.setRoles(roles);
            user.setEmailVerified(false);
            user.setPhoneVerified(false);

            MarketplaceUser savedUser;
            try {
                savedUser = repository.saveAndFlush(user);
            } catch (org.springframework.dao.DataIntegrityViolationException ex) {
                Throwable root = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause() : ex;
                String rootMsg = root.getMessage() != null ? root.getMessage().toLowerCase() : "";
                if (rootMsg.contains("data truncated") || rootMsg.contains("too long") || rootMsg.contains("value too long")) {
                    log.error("[AuthService] Role/column storage failure during registration for role={}: {}", role, root.getMessage());
                    throw new IllegalStateException("Registration failed due to database role column incompatibility. Please contact support.");
                }
                if (rootMsg.contains("duplicate") || rootMsg.contains("unique") || rootMsg.contains("constraint")) {
                    if (rootMsg.contains("username")) {
                        throw new IllegalArgumentException("Username already exists. Please choose a different username.");
                    }
                    throw new IllegalArgumentException("This email already exists. Try another email.");
                }
                log.error("[AuthService] Data integrity failure during registration for role={}: {}", role, root.getMessage());
                throw new IllegalStateException("Registration could not be completed due to a database constraint error.");
            }

            if (verificationService != null) {
                try {
                    verificationService.sendEmailVerification(savedUser);
                } catch (Exception ex) {
                    // Safe log, permit registration to finish
                }
            }

            UserDetails userDetails = createUserDetails(savedUser);
            String token = jwtService.createToken(userDetails);

            return createResponse(token, savedUser);
        }

        public AuthResponse login(LoginRequest request) {
            // Strict validation: role is mandatory and must be one of the four canonical BuildBid roles
            Role requestedRole = parseCanonicalRole(request.role(), false);

            String email = request.email().trim().toLowerCase();

            if (!repository.existsByEmail(email) && !repository.existsByEmailIgnoreCase(email)) {
                throw new UsernameNotFoundException("Please sign up first, then login.");
            }

            MarketplaceUser checkUser = repository.findByEmail(email)
                    .or(() -> repository.findByEmailIgnoreCase(email))
                    .orElse(null);
            if (checkUser != null && checkUser.isDeleted()) {
                throw new UsernameNotFoundException("This account has been permanently deleted.");
            }
            if (checkUser != null && !checkUser.isEnabled()) {
                throw new org.springframework.security.authentication.DisabledException("This account has been deactivated. Please contact support.");
            }

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password())
            );

            MarketplaceUser user = repository.findByEmail(email)
                    .or(() -> repository.findByEmailIgnoreCase(email))
                    .orElseThrow(() -> new UsernameNotFoundException("Please sign up first, then login."));

            // STRICT FOUR-ROLE LOGIN VALIDATION (with legacy SELLER / SERVICE_PROVIDER stored-row compatibility)
            Set<Role> storedRoles = user.getRoles();
            boolean roleMatched = false;
            if (storedRoles != null && !storedRoles.isEmpty()) {
                for (Role userRole : storedRoles) {
                    if (userRole == requestedRole) {
                        roleMatched = true;
                        break;
                    }
                    if (requestedRole == Role.MATERIAL_SELLER && userRole == Role.SELLER) {
                        roleMatched = true;
                        break;
                    }
                    if (requestedRole == Role.PROFESSIONAL && userRole == Role.SERVICE_PROVIDER) {
                        roleMatched = true;
                        break;
                    }
                }
            }

            if (!roleMatched) {
                throw new IllegalArgumentException("Selected role does not match the role registered with this account.");
            }

            UserDetails userDetails = createUserDetails(user);
            String token = jwtService.createToken(userDetails);

            return createResponse(token, user);
        }

        private Role parseCanonicalRole(String rawRole, boolean isRegistration) {
            if (rawRole == null || rawRole.isBlank()) {
                throw new IllegalArgumentException(isRegistration
                        ? "Role is required. Please select CUSTOMER, CONTRACTOR, MATERIAL_SELLER, or PROFESSIONAL."
                        : "Login role is required. Please select CUSTOMER, CONTRACTOR, MATERIAL_SELLER, or PROFESSIONAL.");
            }
            String formatted = rawRole.trim().toUpperCase().replace("-", "_").replace(" ", "_");
            if (formatted.startsWith("ROLE_")) {
                formatted = formatted.substring(5);
            }
            return switch (formatted) {
                case "CUSTOMER" -> Role.CUSTOMER;
                case "CONTRACTOR" -> Role.CONTRACTOR;
                case "MATERIAL_SELLER", "MATERIALSELLER" -> Role.MATERIAL_SELLER;
                case "PROFESSIONAL" -> Role.PROFESSIONAL;
                default -> throw new IllegalArgumentException(
                        "Invalid role selected. Supported roles are: CUSTOMER, CONTRACTOR, MATERIAL_SELLER, PROFESSIONAL."
                );
            };
        }

        private UserDetails createUserDetails(MarketplaceUser user) {
            java.util.List<org.springframework.security.core.GrantedAuthority> authorities = user.getRoles()
                    .stream()
                    .map(r -> new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + r.name()))
                    .collect(Collectors.toList());

            return new CustomUserDetails(
                    user.getId(),
                    user.getEmail(),
                    user.getPasswordHash(),
                    user.isEnabled(),
                    authorities,
                    user.getPasswordUpdatedAt()
            );
        }

        private AuthResponse createResponse(String token, MarketplaceUser user) {
            Set<String> roles = user.getRoles()
                    .stream()
                    .map(Enum::name)
                    .collect(Collectors.toSet());

            return new AuthResponse(
                    token,
                    "Bearer",
                    user.getUsername(),
                    user.getName() != null ? user.getName() : user.getUsername(),
                    user.getEmail(),
                    user.getPhone() != null ? user.getPhone() : "",
                    user.getLocation() != null ? user.getLocation() : "",
                    roles,
                    user.isEmailVerified(),
                    user.isPhoneVerified()
            );
        }
    }


    // ========================================================
    // AUTH CONTROLLER
    // ========================================================

    @RestController
    @RequestMapping("/api/auth")
    public static class AuthController {
        private final AuthService authService;

        public AuthController(AuthService authService) { this.authService = authService; }

        @PostMapping("/register")
        @ResponseStatus(HttpStatus.CREATED)
        public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
            return authService.register(request);
        }

        @PostMapping("/login")
        public AuthResponse login(@Valid @RequestBody LoginRequest request) {
            return authService.login(request);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", ex.getMessage(),
                    "message", ex.getMessage()
            ));
        }

        @ExceptionHandler(BadCredentialsException.class)
        public ResponseEntity<Map<String, String>> handleBadCredentials(BadCredentialsException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "error", "Invalid email or password",
                    "message", "Invalid email or password"
            ));
        }

        @ExceptionHandler(UsernameNotFoundException.class)
        public ResponseEntity<Map<String, String>> handleUserNotFound(UsernameNotFoundException ex) {
            String msg = (ex.getMessage() != null && !ex.getMessage().isBlank()) ? ex.getMessage() : "Please sign up first, then login.";
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "error", msg,
                    "message", msg
            ));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
            String msg = ex.getBindingResult().getFieldErrors().stream()
                    .map(err -> (err.getDefaultMessage() != null ? err.getDefaultMessage() : err.getField() + " is invalid"))
                    .findFirst()
                    .orElse("Validation failed");
            return ResponseEntity.badRequest().body(Map.of(
                    "error", msg,
                    "message", msg
            ));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<Map<String, String>> handleGeneralException(Exception ex) {
            String msg = (ex.getMessage() != null && !ex.getMessage().isBlank()) ? ex.getMessage() : "Authentication request failed";
            return ResponseEntity.badRequest().body(Map.of(
                    "error", msg,
                    "message", msg
            ));
        }
    }


    // ========================================================
    // HEALTH CONTROLLER
    // ========================================================

    @RestController
    public static class HealthController {
        @GetMapping("/api/health")
        public Map<String, String> health() {
            return Map.of("status", "UP", "service", "marketplace-backend");
        }
    }


    // ========================================================
    // PROFILE CONTROLLER
    // ========================================================

    @RestController
    public static class ProfileController {
        private final UserRepository userRepository;

        public ProfileController(UserRepository userRepository) { this.userRepository = userRepository; }

        @GetMapping({"/api/me", "/api/user/profile"})
        public Map<String, Object> currentUser(org.springframework.security.core.Authentication authentication) {
            if (authentication == null || !authentication.isAuthenticated()) {
                throw new BadCredentialsException("Unauthenticated user");
            }
            String email = authentication.getName();

            MarketplaceUser user = userRepository.findByEmail(email)
                    .orElseGet(() -> userRepository.findByUsername(email)
                            .orElseThrow(() -> new UsernameNotFoundException("User not found")));

            String displayName = (user.getName() != null && !user.getName().isBlank())
                    ? user.getName().trim()
                    : (user.getUsername() != null ? user.getUsername().trim() : "");

            Map<String, Object> profile = new java.util.HashMap<>();
            profile.put("id", user.getId());
            profile.put("name", displayName);
            profile.put("fullName", displayName);
            profile.put("username", user.getUsername() != null ? user.getUsername() : "");
            profile.put("email", user.getEmail() != null ? user.getEmail() : "");
            profile.put("phone", user.getPhone() != null ? user.getPhone() : "");
            profile.put("location", user.getLocation() != null ? user.getLocation() : "");
            profile.put("title", user.getTitle() != null ? user.getTitle() : "");
            profile.put("pincode", user.getPincode() != null ? user.getPincode() : "");
            profile.put("bio", user.getBio() != null ? user.getBio() : "");
            profile.put("about", user.getBio() != null ? user.getBio() : "");
            profile.put("profilePhotoUrl", user.getProfilePhotoUrl() != null ? user.getProfilePhotoUrl() : "");
            profile.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : "");
            profile.put("roles", user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()));
            profile.put("enabled", user.isEnabled());
            profile.put("emailVerified", user.isEmailVerified());
            profile.put("emailVerifiedAt", user.getEmailVerifiedAt() != null ? user.getEmailVerifiedAt().toString() : null);
            profile.put("phoneVerified", user.isPhoneVerified());
            profile.put("phoneVerifiedAt", user.getPhoneVerifiedAt() != null ? user.getPhoneVerifiedAt().toString() : null);
            profile.put("passwordUpdatedAt", user.getPasswordUpdatedAt() != null ? user.getPasswordUpdatedAt().toString() : null);
            return profile;
        }
    }


    // ========================================================
    // WEB CONFIGURATION
    // ========================================================

    @Configuration
    public static class WebConfig implements org.springframework.web.servlet.config.annotation.WebMvcConfigurer {
        @Override
        public void addResourceHandlers(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry registry) {
            registry.addResourceHandler("/**")
                    .addResourceLocations("classpath:/static/")
                    .setCachePeriod(3600);
        }
    }
}
