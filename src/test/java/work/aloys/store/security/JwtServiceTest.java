package work.aloys.store.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JwtService Unit Tests")
class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey",
                "test-secret-key-for-unit-tests-only-32chars");
        ReflectionTestUtils.setField(jwtService, "expirationMs", 3600000L);
    }

    private UserDetails buildUser(String username) {
        return User.withUsername(username)
                .password("password")
                .authorities("ROLE_USER")
                .build();
    }

    @Test
    @DisplayName("generateToken produces a non-blank token")
    void generateToken_producesToken() {
        String token = jwtService.generateToken(buildUser("alice"));
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("extractUsername returns the correct subject")
    void extractUsername_returnsCorrectSubject() {
        UserDetails user = buildUser("alice");
        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
    }

    @Test
    @DisplayName("isTokenValid returns true for fresh token with matching user")
    void isTokenValid_trueForValidToken() {
        UserDetails user = buildUser("alice");
        String token = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(token, user)).isTrue();
    }

    @Test
    @DisplayName("isTokenValid returns false for token with different username")
    void isTokenValid_falseForWrongUser() {
        String token = jwtService.generateToken(buildUser("alice"));
        UserDetails differentUser = buildUser("bob");

        assertThat(jwtService.isTokenValid(token, differentUser)).isFalse();
    }

    @Test
    @DisplayName("isTokenValid returns false for expired token")
    void isTokenValid_falseForExpiredToken() {
        // Issue a token that expired 1 second ago
        ReflectionTestUtils.setField(jwtService, "expirationMs", -1000L);
        UserDetails user = buildUser("alice");
        String token = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(token, user)).isFalse();
    }
}
