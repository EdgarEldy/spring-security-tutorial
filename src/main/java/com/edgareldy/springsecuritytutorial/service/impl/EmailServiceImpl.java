package com.edgareldy.springsecuritytutorial.service.impl;

import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

/**
 * Renders the Thymeleaf templates and sends them on the email executor. A send
 * that fails is retried inside that thread, so the caller never waits.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@Service
@Retryable(retryFor = MailException.class,
        maxAttemptsExpression = "${app.mail.retry.max-attempts:3}",
        backoff = @Backoff(delayExpression = "${app.mail.retry.delay-ms:2000}", multiplier = 2))
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final String frontendUrl;
    private final String from;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            SpringTemplateEngine templateEngine,
            @Value("${app.frontend-url}") String frontendUrl,
            @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.frontendUrl = frontendUrl;
        this.from = from;
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendActivationEmail(User user, String otp) {
        send(user, "Activate your account", "activate_account", Map.of("code", otp));
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendPasswordResetEmail(User user, String token) {
        String link = frontendUrl + "/auth/reset-password?token=" + token;
        send(user, "Reset your password", "reset_password", Map.of("link", link, "token", token));
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendPasswordResetOtpEmail(User user, String otp) {
        send(user, "Your password reset code", "reset_password_otp", Map.of("code", otp));
    }

    private void send(User user, String subject, String template, Map<String, Object> variables) {
        Context context = new Context(Locale.ENGLISH);
        context.setVariables(variables);
        context.setVariable("firstName", user.getFirstName());
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(user.getEmail());
            helper.setSubject(subject);
            helper.setText(templateEngine.process(template, context), true);
            mailSender.send(message);
            log.info("Sent email with subject '{}'", subject);
        } catch (MessagingException ex) {
            log.error("Failed to build email with subject '{}'", subject, ex);
        }
    }
}
