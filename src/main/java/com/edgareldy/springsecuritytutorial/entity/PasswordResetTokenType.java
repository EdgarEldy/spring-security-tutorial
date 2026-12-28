package com.edgareldy.springsecuritytutorial.entity;


/**
 * How a password reset secret reaches the user: a long link token or a short code.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public enum PasswordResetTokenType {
    LINK,
    OTP
}
