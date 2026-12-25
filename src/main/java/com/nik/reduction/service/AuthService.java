package com.nik.reduction.service;

import com.nik.reduction.dto.AuthResponse;
import com.nik.reduction.model.UserAccount;
import com.nik.reduction.repository.PantryRepository;
import com.nik.reduction.repository.RecipeRepository;
import com.nik.reduction.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PantryRepository pantry;
    private final RecipeRepository recipes;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final long tokenTtlSeconds;

    public AuthService(
            UserAccountRepository users,
            PantryRepository pantry,
            RecipeRepository recipes,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            JdbcTemplate jdbcTemplate,
            @Value("${security.jwt.access-token-ttl-seconds:900}") long tokenTtlSeconds) {
        this.users = users;
        this.pantry = pantry;
        this.recipes = recipes;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.jdbcTemplate = jdbcTemplate;
        this.tokenTtlSeconds = tokenTtlSeconds;
    }

    @Transactional
    public AuthResponse register(String email, String password) {
        String normalizedEmail = normalizeEmail(email);
        jdbcTemplate.queryForObject(
                "SELECT id FROM registration_lock WHERE id = 1 FOR UPDATE", Long.class);
        if (users.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        boolean firstAccount = users.count() == 0;
        UserAccount user = new UserAccount();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user = users.saveAndFlush(user);

        if (firstAccount) {
            pantry.claimUnownedItems(user.getId());
            recipes.claimUnownedRecipes(user.getId());
        }
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String email, String password) {
        UserAccount user = users.findByEmail(normalizeEmail(email))
                .filter(account -> passwordEncoder.matches(password, account.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return issueToken(user);
    }

    private AuthResponse issueToken(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(tokenTtlSeconds))
                .claim("email", user.getEmail())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponse(token, "Bearer", tokenTtlSeconds, user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
