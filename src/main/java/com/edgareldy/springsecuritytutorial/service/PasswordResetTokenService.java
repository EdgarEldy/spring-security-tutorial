package com.edgareldy.springsecuritytutorial.service;

import com.edgareldy.springsecuritytutorial.entity.User;

/**
 * Password reset secrets, either as an emailed link or as a numeric code.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public interface PasswordResetTokenService {

    String generateLink(User user);

    String generateOtp(User user);

    boolean canIssueLink(User user);

    boolean canIssueOtp(User user);

    User validateAndConsume(String token);

    User verifyOtp(String email, String otp);

    User validateAndConsumeOtp(String email, String otp);
}
