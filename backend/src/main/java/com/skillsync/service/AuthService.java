package com.skillsync.service;

import com.skillsync.dto.auth.*;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.util.OtpUtil;
import jakarta.servlet.http.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);
    private static final Pattern PASSWORD=Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,100}$");
    private final UserRepository users;
    private final EmailVerificationRepository emailVerifications;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final JavaMailSender mailSender;
    @Value("${mail.from}") private String mailFrom;
    @Value("${spring.mail.username:}") private String mailUsername = "";
    @Value("${skillsync.otp.expiry-minutes:5}") private int expiryMinutes;
    @Value("${skillsync.otp.resend-cooldown-seconds:60}") private int resendCooldown;
    @Value("${skillsync.otp.max-attempts:5}") private int maxAttempts;
    @Value("${skillsync.auth.max-login-attempts:5}") private int maxLoginAttempts = 5;
    @Value("${skillsync.auth.login-lock-minutes:15}") private int loginLockMinutes = 15;

    public AuthService(UserRepository users,EmailVerificationRepository emailVerifications,PasswordResetTokenRepository resetTokens,
                       PasswordEncoder encoder,AuthenticationManager authenticationManager,JavaMailSender mailSender){
        this.users=users;this.emailVerifications=emailVerifications;this.resetTokens=resetTokens;
        this.encoder=encoder;this.authenticationManager=authenticationManager;this.mailSender=mailSender;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request){
        String email=normalize(request.email());
        if(!request.password().equals(request.confirmPassword()))throw bad("Password and confirm password do not match.");
        validatePassword(request.password());
        if(users.existsByEmailIgnoreCase(email))throw conflict("An account with this email already exists.");
        User user=new User();
        user.setFullName(request.fullName().trim());user.setEmail(email);user.setPasswordHash(encoder.encode(request.password()));
        user.setPhoneNumber(nullable(request.phoneNumber()));user.setCollegeName(nullable(request.collegeName()));
        user.setDepartment(nullable(request.department()));user.setGraduationYear(nullable(request.graduationYear()));
        user.setAccountStatus("PENDING");user.setEmailVerified(false);
        user=users.save(user);
        String otp=OtpUtil.generateSixDigitOtp();
        EmailVerification verification=new EmailVerification();
        verification.setUser(user);verification.setOtpHash(OtpUtil.hashOtp(otp));verification.setExpiresAt(LocalDateTime.now().plusMinutes(expiryMinutes));
        verification.setResendAvailableAt(LocalDateTime.now().plusSeconds(resendCooldown));verification.setAttemptCount(0);verification.setStatus("PENDING");
        emailVerifications.save(verification);
        sendOtp(email,"Verify your SkillSync email",otp);
        return new AuthResponse(user.getId(),user.getFullName(),user.getEmail(),false,user.getRole());
    }

    @Transactional
    public AuthResponse verifyEmail(OtpRequest request){
        User user=findUser(request.email());
        EmailVerification verification=emailVerifications.findByUser(user).orElseThrow(()->bad("No email verification request is pending."));
        if(user.isEmailVerified()||"USED".equals(verification.getStatus()))throw bad("Email verification has already been completed.");
        validateEmailVerification(verification);
        verification.setAttemptCount(verification.getAttemptCount()+1);
        if(!OtpUtil.matches(request.otp(),verification.getOtpHash())){
            invalidateEmailAttempts(verification);throw bad("The OTP is invalid.");
        }
        verification.setStatus("USED");verification.setUsedAt(LocalDateTime.now());emailVerifications.save(verification);
        user.setEmailVerified(true);user.setAccountStatus("ACTIVE");users.save(user);
        return new AuthResponse(user.getId(),user.getFullName(),user.getEmail(),true,user.getRole());
    }

    @Transactional
    public void resendOtp(EmailRequest request){
        User user=findUser(request.email());
        if(user.isEmailVerified())throw bad("Email verification has already been completed.");
        EmailVerification verification=emailVerifications.findByUser(user).orElseThrow(()->bad("No email verification request is available."));
        if(LocalDateTime.now().isBefore(verification.getResendAvailableAt()))throw tooMany("Please wait before requesting another OTP.");
        String otp=OtpUtil.generateSixDigitOtp();
        verification.setOtpHash(OtpUtil.hashOtp(otp));verification.setExpiresAt(LocalDateTime.now().plusMinutes(expiryMinutes));
        verification.setResendAvailableAt(LocalDateTime.now().plusSeconds(resendCooldown));verification.setAttemptCount(0);verification.setStatus("PENDING");verification.setUsedAt(null);
        emailVerifications.save(verification);sendOtp(user.getEmail(),"Your new SkillSync verification OTP",otp);
    }

    @Transactional
    public AuthResponse login(LoginRequest request,HttpServletRequest httpRequest,HttpServletResponse httpResponse){
        Authentication authentication;
        try {
            authentication=authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(normalize(request.email()),request.password()));
        } catch (BadCredentialsException exception) {
            users.findByEmailIgnoreCase(normalize(request.email())).ifPresent(user -> {
                int attempts = user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts();
                attempts++;
                user.setFailedLoginAttempts(attempts);
                if (attempts >= maxLoginAttempts) {
                    user.setLockedUntil(LocalDateTime.now().plusMinutes(loginLockMinutes));
                }
                users.save(user);
            });
            throw exception;
        }
        org.springframework.security.core.context.SecurityContext context=SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context,httpRequest,httpResponse);
        AuthenticatedUser principal=(AuthenticatedUser)authentication.getPrincipal();User user=principal.getUser();
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
        return new AuthResponse(user.getId(),user.getFullName(),user.getEmail(),user.isEmailVerified(),user.getRole());
    }

    public void logout(HttpServletRequest request,HttpServletResponse response){
        SecurityContextHolder.clearContext();
        HttpSession session=request.getSession(false);if(session!=null)session.invalidate();
        Cookie sessionCookie=new Cookie("JSESSIONID","");sessionCookie.setPath("/");sessionCookie.setHttpOnly(true);sessionCookie.setMaxAge(0);response.addCookie(sessionCookie);
        Cookie csrfCookie=new Cookie("XSRF-TOKEN","");csrfCookie.setPath("/");csrfCookie.setMaxAge(0);response.addCookie(csrfCookie);
    }

    @Transactional
    public void forgotPassword(EmailRequest request){
        users.findByEmailIgnoreCase(normalize(request.email())).ifPresent(user->{
            if(!user.isEmailVerified()||!"ACTIVE".equalsIgnoreCase(user.getAccountStatus()))return;
            resetTokens.findTopByUserOrderByCreatedAtDesc(user).ifPresent(token->{
                if("PENDING".equals(token.getStatus())||"VERIFIED".equals(token.getStatus())){token.setStatus("INVALIDATED");resetTokens.save(token);}
            });
            String otp=OtpUtil.generateSixDigitOtp();
            PasswordResetToken token=new PasswordResetToken();
            token.setUser(user);token.setOtpHash(OtpUtil.hashOtp(otp));token.setExpiresAt(LocalDateTime.now().plusMinutes(expiryMinutes));
            token.setAttemptCount(0);token.setStatus("PENDING");resetTokens.save(token);
            try {
                sendOtp(user.getEmail(), "Reset your SkillSync password", otp);
            } catch (SkillSyncException exception) {
                LOGGER.warn("Password reset email could not be delivered; keeping the response generic to protect account privacy.");
            }
        });
    }

    @Transactional
    public void verifyResetOtp(OtpRequest request){
        User user=findUser(request.email());
        PasswordResetToken token=resetTokens.findTopByUserOrderByCreatedAtDesc(user).orElseThrow(()->bad("No password reset request is pending."));
        validateResetState(token);
        token.setAttemptCount(token.getAttemptCount()+1);
        if(!OtpUtil.matches(request.otp(),token.getOtpHash())){invalidateResetAttempts(token);throw bad("The OTP is invalid.");}
        token.setStatus("VERIFIED");token.setVerifiedAt(LocalDateTime.now());resetTokens.save(token);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request){
        if(!request.newPassword().equals(request.confirmPassword()))throw bad("Password and confirm password do not match.");
        validatePassword(request.newPassword());
        User user=findUser(request.email());
        PasswordResetToken token=resetTokens.findTopByUserOrderByCreatedAtDesc(user).orElseThrow(()->bad("No password reset request is pending."));
        validateResetState(token);
        if(!"VERIFIED".equals(token.getStatus()))throw bad("Verify the reset OTP before setting a new password.");
        if(!OtpUtil.matches(request.otp(),token.getOtpHash())){token.setAttemptCount(token.getAttemptCount()+1);invalidateResetAttempts(token);throw bad("The OTP is invalid.");}
        user.setPasswordHash(encoder.encode(request.newPassword()));users.save(user);
        token.setStatus("USED");token.setUsedAt(LocalDateTime.now());resetTokens.save(token);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request,Authentication authentication){
        if(authentication==null||!(authentication.getPrincipal() instanceof AuthenticatedUser principal))throw new SkillSyncException("Authentication is required.",HttpStatus.UNAUTHORIZED);
        if(!request.newPassword().equals(request.confirmPassword()))throw bad("Password and confirm password do not match.");
        validatePassword(request.newPassword());
        if(!encoder.matches(request.currentPassword(),principal.getUser().getPasswordHash()))throw bad("The current password is incorrect.");
        if(encoder.matches(request.newPassword(),principal.getUser().getPasswordHash()))throw bad("The new password must be different from the current password.");
        principal.getUser().setPasswordHash(encoder.encode(request.newPassword()));users.save(principal.getUser());
    }

    public AuthResponse getAuthenticatedUser(Authentication authentication){
        if(authentication==null||!(authentication.getPrincipal() instanceof AuthenticatedUser principal))throw new SkillSyncException("Authentication is required.",HttpStatus.UNAUTHORIZED);
        User user=principal.getUser();return new AuthResponse(user.getId(),user.getFullName(),user.getEmail(),user.isEmailVerified(),user.getRole());
    }

    private void validateEmailVerification(EmailVerification verification){
        if("USED".equals(verification.getStatus())||"EXPIRED".equals(verification.getStatus())||"INVALIDATED".equals(verification.getStatus()))throw bad("This OTP is no longer valid.");
        if(LocalDateTime.now().isAfter(verification.getExpiresAt())){verification.setStatus("EXPIRED");emailVerifications.save(verification);throw bad("The OTP has expired.");}
        if(verification.getAttemptCount()>=maxAttempts){verification.setStatus("INVALIDATED");emailVerifications.save(verification);throw tooMany("Too many invalid OTP attempts.");}
    }
    private void invalidateEmailAttempts(EmailVerification verification){if(verification.getAttemptCount()>=maxAttempts)verification.setStatus("INVALIDATED");emailVerifications.save(verification);}
    private void validateResetState(PasswordResetToken token){
        if("USED".equals(token.getStatus())||"EXPIRED".equals(token.getStatus())||"INVALIDATED".equals(token.getStatus()))throw bad("This password reset OTP is no longer valid.");
        if(LocalDateTime.now().isAfter(token.getExpiresAt())){token.setStatus("EXPIRED");resetTokens.save(token);throw bad("The password reset OTP has expired.");}
        if(token.getAttemptCount()>=maxAttempts){token.setStatus("INVALIDATED");resetTokens.save(token);throw tooMany("Too many invalid OTP attempts.");}
    }
    private void invalidateResetAttempts(PasswordResetToken token){if(token.getAttemptCount()>=maxAttempts)token.setStatus("INVALIDATED");resetTokens.save(token);}
    private void validatePassword(String password){if(!PASSWORD.matcher(password).matches())throw bad("Password must be 8-100 characters and include uppercase, lowercase, a number and a special character.");}
    private void sendOtp(String recipient,String subject,String otp){
        SimpleMailMessage message=new SimpleMailMessage();
        String fromAddress = (mailFrom != null && !mailFrom.isBlank()) ? mailFrom : mailUsername;
        if (fromAddress != null && !fromAddress.isBlank()) {
            message.setFrom(fromAddress);
        }
        message.setTo(recipient);message.setSubject(subject);
        message.setText("Use this one-time verification code for SkillSync: "+otp+"\n\nIt expires in "+expiryMinutes+" minutes.");
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            LOGGER.error("SMTP delivery failed: {}", exception.getMessage(), exception);
            throw new SkillSyncException("The verification email could not be sent.", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
    private User findUser(String email){return users.findByEmailIgnoreCase(normalize(email)).orElseThrow(()->bad("Account not found."));}
    private String normalize(String email){return email==null?"":email.trim().toLowerCase();}
    private String nullable(String value){return value==null||value.isBlank()?null:value.trim();}
    private SkillSyncException bad(String message){return new SkillSyncException(message,HttpStatus.BAD_REQUEST);}
    private SkillSyncException conflict(String message){return new SkillSyncException(message,HttpStatus.CONFLICT);}
    private SkillSyncException tooMany(String message){return new SkillSyncException(message,HttpStatus.TOO_MANY_REQUESTS);}
}
