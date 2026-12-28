package com.edgareldy.springsecuritytutorial.service;

import com.edgareldy.springsecuritytutorial.entity.User;

/**
 * Issues, rotates and revokes refresh tokens.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public interface RefreshTokenService {

    String generate(User user);

    /** Returns the owner and destroys the token: each one can be exchanged once. */
    User consume(String rawToken);

    void revokeAll(User user);
}
