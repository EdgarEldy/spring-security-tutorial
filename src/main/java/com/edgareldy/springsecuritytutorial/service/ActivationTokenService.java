package com.edgareldy.springsecuritytutorial.service;

import com.edgareldy.springsecuritytutorial.entity.User;

/**
 * Issues and checks the numeric code that activates a new account.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public interface ActivationTokenService {

    String generate(User user);

    boolean canIssue(User user);

    User validate(String email, String otp);
}
