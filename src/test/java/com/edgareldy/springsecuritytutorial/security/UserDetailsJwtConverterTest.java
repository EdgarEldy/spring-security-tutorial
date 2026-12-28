package com.edgareldy.springsecuritytutorial.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.edgareldy.springsecuritytutorial.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

/**
 * Unit tests for {@link UserDetailsJwtConverter}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
class UserDetailsJwtConverterTest {

    private final User user = User.builder()
            .id(7L).email("jane@example.com").enabled(true).accountLocked(false).tokenVersion(1).build();
    private final UserDetailsJwtConverter converter = new UserDetailsJwtConverter(email -> user);

    @Test
    void _01_ShouldAuthenticateTheUser_WhenTheVersionMatches() {
        assertThat(converter.convert(jwt(1)).getPrincipal()).isEqualTo(user);
    }

    @Test
    void _02_ShouldReject_WhenTheVersionIsOutdated() {
        assertThatThrownBy(() -> converter.convert(jwt(0))).isInstanceOf(InvalidBearerTokenException.class);
    }

    @Test
    void _03_ShouldReject_WhenTheAccountIsLocked() {
        user.setAccountLocked(true);

        assertThatThrownBy(() -> converter.convert(jwt(1))).isInstanceOf(InvalidBearerTokenException.class);
    }

    private Jwt jwt(long version) {
        return Jwt.withTokenValue("value").header("alg", "HS256")
                .subject("jane@example.com").claim(JwtService.VERSION_CLAIM, version).claim(JwtService.USER_ID_CLAIM, 7L).build();
    }
}
