package com.edgareldy.springsecuritytutorial.security;

import com.edgareldy.springsecuritytutorial.entity.User;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

/**
 * Turns a verified JWT into an authentication backed by the current database
 * state, so that locking, disabling or a password reset takes effect at once.
 * Not a component: Spring MVC would register it as a web converter.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public class UserDetailsJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserDetailsService userDetailsService;

    public UserDetailsJwtConverter(UserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        User user = (User) userDetailsService.loadUserByUsername(jwt.getSubject());
        Number version = jwt.getClaim(JwtService.VERSION_CLAIM);
        Number id = jwt.getClaim(JwtService.USER_ID_CLAIM);
        if (id == null || !Long.valueOf(id.longValue()).equals(user.getId())
                || !user.isEnabled() || !user.isAccountNonLocked()
                || version == null || version.intValue() != user.getTokenVersion()) {
            throw new InvalidBearerTokenException("Token is no longer valid for this account");
        }
        return UsernamePasswordAuthenticationToken.authenticated(user, jwt.getTokenValue(), user.getAuthorities());
    }
}
