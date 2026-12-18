package com.skillsync.service;

import com.skillsync.dto.auth.*;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.util.OtpUtil;
import jakarta.servlet.http.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock EmailVerificationRepository emailVerifications;
    @Mock PasswordResetTokenRepository resetTokens;
    @Mock AuthenticationManager authenticationManager;
    @Mock JavaMailSender mailSender;
    @Mock HttpServletRequest request;
    @Mock HttpServletResponse response;
    private AuthService service;
    private BCryptPasswordEncoder encoder;

    @BeforeEach void setUp(){
        encoder=new BCryptPasswordEncoder();
        service=new AuthService(users,emailVerifications,resetTokens,encoder,authenticationManager,mailSender);
        ReflectionTestUtils.setField(service,"mailFrom","no-reply@skillsync.test");
        ReflectionTestUtils.setField(service,"expiryMinutes",5);
        ReflectionTestUtils.setField(service,"resendCooldown",60);
        ReflectionTestUtils.setField(service,"maxAttempts",5);
    }
    @Test void successfulRegistration(){
        when(users.existsByEmailIgnoreCase("student@campus.edu")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(inv->{User u=inv.getArgument(0);u.setId(1L);return u;});
        AuthResponse result=service.register(validRegistration());
        assertFalse(result.emailVerified());
        ArgumentCaptor<User> captor=ArgumentCaptor.forClass(User.class);verify(users).save(captor.capture());
        assertEquals("PENDING",captor.getValue().getAccountStatus());
        verify(mailSender).send(any(SimpleMailMessage.class));
    }
    @Test void duplicateRegistration(){
        when(users.existsByEmailIgnoreCase("student@campus.edu")).thenReturn(true);
        assertThrows(SkillSyncException.class,()->service.register(validRegistration()));
    }
    @Test void successfulEmailVerification(){
        User user=pendingUser();EmailVerification verification=emailVerification(user,"123456");
        when(users.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));
        when(emailVerifications.findByUser(user)).thenReturn(Optional.of(verification));
        AuthResponse result=service.verifyEmail(new OtpRequest("student@campus.edu","123456"));
        assertTrue(result.emailVerified());assertTrue(user.isEmailVerified());assertEquals("USED",verification.getStatus());
    }
    @Test void invalidOtp(){
        User user=pendingUser();EmailVerification verification=emailVerification(user,"123456");
        when(users.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));
        when(emailVerifications.findByUser(user)).thenReturn(Optional.of(verification));
        assertThrows(SkillSyncException.class,()->service.verifyEmail(new OtpRequest("student@campus.edu","999999")));
        assertEquals(1,verification.getAttemptCount());
    }
    @Test void expiredOtp(){
        User user=pendingUser();EmailVerification verification=emailVerification(user,"123456");verification.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(users.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));
        when(emailVerifications.findByUser(user)).thenReturn(Optional.of(verification));
        assertThrows(SkillSyncException.class,()->service.verifyEmail(new OtpRequest("student@campus.edu","123456")));
        assertEquals("EXPIRED",verification.getStatus());
    }
    @Test void successfulLogin(){
        User user=pendingUser();user.setEmailVerified(true);user.setAccountStatus("ACTIVE");
        AuthenticatedUser principal=new AuthenticatedUser(user);
        Authentication authentication=new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        AuthResponse result=service.login(new LoginRequest("student@campus.edu","Strong1!pass"),request,response);
        assertTrue(result.emailVerified());
    }
    @Test void incorrectPassword(){
        when(authenticationManager.authenticate(any(Authentication.class))).thenThrow(new BadCredentialsException("bad"));
        assertThrows(BadCredentialsException.class,()->service.login(new LoginRequest("student@campus.edu","Wrong1!pass"),request,response));
    }
    @Test void repeatedIncorrectPasswordsTemporarilyLockAccount(){
        User user=pendingUser();
        ReflectionTestUtils.setField(service,"maxLoginAttempts",3);
        when(authenticationManager.authenticate(any(Authentication.class))).thenThrow(new BadCredentialsException("bad"));
        when(users.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));

        for(int attempt=0;attempt<3;attempt++){
            assertThrows(BadCredentialsException.class,
                    ()->service.login(new LoginRequest("student@campus.edu","Wrong1!pass"),request,response));
        }

        assertEquals(3,user.getFailedLoginAttempts());
        assertNotNull(user.getLockedUntil());
        verify(users,times(3)).save(user);
    }
    @Test void loginBeforeVerification(){
        when(authenticationManager.authenticate(any(Authentication.class))).thenThrow(new DisabledException("disabled"));
        assertThrows(DisabledException.class,()->service.login(new LoginRequest("student@campus.edu","Strong1!pass"),request,response));
    }
    @Test void successfulLogout(){
        HttpSession session=mock(HttpSession.class);when(request.getSession(false)).thenReturn(session);
        service.logout(request,response);
        verify(session).invalidate();verify(response,atLeastOnce()).addCookie(any(Cookie.class));
    }
    @Test void forgotPassword(){
        User user=pendingUser();user.setEmailVerified(true);user.setAccountStatus("ACTIVE");
        when(users.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));
        service.forgotPassword(new EmailRequest("student@campus.edu"));
        verify(resetTokens).save(argThat(token->token.getOtpHash().matches("[a-f0-9]{64}")&&"PENDING".equals(token.getStatus())));
    }
    @Test void successfulPasswordReset(){
        User user=pendingUser();PasswordResetToken token=new PasswordResetToken();
        token.setUser(user);token.setOtpHash(OtpUtil.hashOtp("123456"));token.setExpiresAt(LocalDateTime.now().plusMinutes(5));token.setStatus("VERIFIED");
        when(users.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));
        when(resetTokens.findTopByUserOrderByCreatedAtDesc(user)).thenReturn(Optional.of(token));
        service.resetPassword(new ResetPasswordRequest("student@campus.edu","123456","NewStrong1!","NewStrong1!"));
        assertEquals("USED",token.getStatus());assertTrue(encoder.matches("NewStrong1!",user.getPasswordHash()));
    }
    @Test void unauthorizedPasswordChange(){
        assertThrows(SkillSyncException.class,()->service.changePassword(new ChangePasswordRequest("Old1!pass","NewStrong1!","NewStrong1!"),null));
    }

    private RegisterRequest validRegistration(){return new RegisterRequest("Student Name","student@campus.edu","Strong1!pass","Strong1!pass","+919876543210","Campus","CSE","2027");}
    private User pendingUser(){User u=new User();u.setId(1L);u.setFullName("Student Name");u.setEmail("student@campus.edu");u.setPasswordHash(encoder.encode("Strong1!pass"));u.setAccountStatus("PENDING");u.setEmailVerified(false);return u;}
    private EmailVerification emailVerification(User user,String otp){EmailVerification v=new EmailVerification();v.setUser(user);v.setOtpHash(OtpUtil.hashOtp(otp));v.setExpiresAt(LocalDateTime.now().plusMinutes(5));v.setResendAvailableAt(LocalDateTime.now().minusSeconds(1));v.setAttemptCount(0);v.setStatus("PENDING");return v;}
}
