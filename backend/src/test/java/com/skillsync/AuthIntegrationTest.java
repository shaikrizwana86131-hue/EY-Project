package com.skillsync;

import com.skillsync.entity.User;
import com.skillsync.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired UserRepository users;
    @Autowired EmailVerificationRepository emailVerifications;
    @Autowired PasswordResetTokenRepository resetTokens;
    @Autowired PasswordEncoder encoder;
    @MockitoBean JavaMailSender mailSender;

    @BeforeEach void clean(){
        resetTokens.deleteAll();emailVerifications.deleteAll();users.deleteAll();
    }
    @Test void successfulRegistration() throws Exception{
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json").content("""
{"fullName":"Student Name","email":"student@campus.edu","password":"Strong1!pass","confirmPassword":"Strong1!pass","phoneNumber":"+919876543210","collegeName":"Campus","department":"CSE","graduationYear":"2027"}"""))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data.emailVerified").value(false));
    }
    @Test void registrationFailsAndRollsBackWhenOtpEmailCannotBeSent() throws Exception{
        doThrow(new MailSendException("SMTP unavailable")).when(mailSender).send(any(SimpleMailMessage.class));
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json").content("""
{"fullName":"Student Name","email":"student@campus.edu","password":"Strong1!pass","confirmPassword":"Strong1!pass"}"""))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("The verification email could not be sent."));
        org.junit.jupiter.api.Assertions.assertFalse(users.existsByEmailIgnoreCase("student@campus.edu"));
    }
    @Test void duplicateRegistration() throws Exception{
        saveUser("student@campus.edu",false);
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json").content("""
{"fullName":"Student Name","email":"student@campus.edu","password":"Strong1!pass","confirmPassword":"Strong1!pass"}"""))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.success").value(false));
    }
    @Test void loginBeforeVerification() throws Exception{
        saveUser("student@campus.edu",false);
        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("""
{"email":"student@campus.edu","password":"Strong1!pass"}"""))
        .andExpect(status().isForbidden()).andExpect(jsonPath("$.success").value(false));
    }
    @Test void anonymousProtectedEndpoint() throws Exception{
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false));
    }
    @Test void studentProfileRequiresAuthentication() throws Exception{
        mockMvc.perform(get("/api/profile")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false));
    }
    @Test void openApiDocumentDescribesPracticeEndpointsForAuthenticatedUsers() throws Exception{
        mockMvc.perform(get("/v3/api-docs").with(user("student").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/practice/coding/questions']").exists())
        .andExpect(jsonPath("$.paths['/api/resume/analyze']").exists());
    }
    @Test void openApiDocumentRequiresAuthentication() throws Exception{
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
    }
    @Test void forgotPasswordIsPublic() throws Exception{
        mockMvc.perform(post("/api/auth/forgot-password").with(csrf()).contentType("application/json").content("""
{"email":"unknown@campus.edu"}"""))
        .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
    }
    private void saveUser(String email,boolean active){
        User user=new User();user.setFullName("Student Name");user.setEmail(email);user.setPasswordHash(encoder.encode("Strong1!pass"));
        user.setAccountStatus(active?"ACTIVE":"PENDING");user.setEmailVerified(active);users.saveAndFlush(user);
    }
}
