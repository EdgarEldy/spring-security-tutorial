package com.edgareldy.springsecuritytutorial.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.entity.User;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Unit tests for {@link EmailServiceImpl}, rendering the real templates.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailServiceImpl emailService;
    private MimeMessage message;
    private User user;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        emailService = new EmailServiceImpl(mailSender, engine, "http://front.test", "noreply@example.com");
        message = new MimeMessage(Session.getInstance(new Properties()));
        user = User.builder().firstName("Ada").email("ada@example.com").build();
    }

    @Test
    void _01_ShouldContainTheCode_WhenTheActivationEmailIsSent() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailService.sendActivationEmail(user, "123456");

        assertSent("Activate your account", "123456");
    }

    @Test
    void _02_ShouldContainTheFrontendLink_WhenTheResetEmailIsSent() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailService.sendPasswordResetEmail(user, "reset-token");

        assertSent("Reset your password", "http://front.test/auth/reset-password?token=reset-token");
    }

    @Test
    void _03_ShouldContainTheCode_WhenTheResetCodeEmailIsSent() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailService.sendPasswordResetOtpEmail(user, "654321");

        assertSent("Your password reset code", "654321");
    }

    @Test
    void _04_ShouldRunOnTheEmailExecutor_WhenEmailsAreSent() throws NoSuchMethodException {
        for (String name : new String[] {"sendActivationEmail", "sendPasswordResetEmail", "sendPasswordResetOtpEmail"}) {
            Async async = EmailServiceImpl.class.getMethod(name, User.class, String.class).getAnnotation(Async.class);
            assertThat(async.value()).isEqualTo("emailTaskExecutor");
        }
    }

    private void assertSent(String subject, String expected) throws Exception {
        verify(mailSender).send(message);
        message.saveChanges();
        assertThat(message.getSubject()).isEqualTo(subject);
        assertThat(message.getContent().toString()).contains(expected);
    }
}
