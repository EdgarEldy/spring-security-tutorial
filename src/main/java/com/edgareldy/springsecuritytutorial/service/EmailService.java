package com.edgareldy.springsecuritytutorial.service;

import com.edgareldy.springsecuritytutorial.entity.User;

/**
 * Sends the account lifecycle emails.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public interface EmailService {

    void sendActivationEmail(User user, String otp);

    void sendPasswordResetEmail(User user, String token);

    void sendPasswordResetOtpEmail(User user, String otp);
}
