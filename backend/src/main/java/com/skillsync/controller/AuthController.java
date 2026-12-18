package com.skillsync.controller;
import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.auth.*;
import com.skillsync.service.AuthService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;
    public AuthController(AuthService service){this.service=service;}
    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<Void>> csrf(CsrfToken token){token.getToken();return ResponseEntity.ok(ApiResponse.success("CSRF token is available in the XSRF-TOKEN cookie."));}
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Registration successful. Verify the OTP sent to your email.",service.register(request)));
    }
    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyEmail(@Valid @RequestBody OtpRequest request){
        return ResponseEntity.ok(ApiResponse.success("Email verified successfully.",service.verifyEmail(request)));
    }
    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<Void>> resend(@Valid @RequestBody EmailRequest request){service.resendOtp(request);return ResponseEntity.ok(ApiResponse.success("A new OTP was sent when the account was eligible."));}
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,HttpServletRequest httpRequest,HttpServletResponse httpResponse){
        return ResponseEntity.ok(ApiResponse.success("Login successful.",service.login(request,httpRequest,httpResponse)));
    }
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request,HttpServletResponse response){service.logout(request,response);return ResponseEntity.ok(ApiResponse.success("Logout successful."));}
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgot(@Valid @RequestBody EmailRequest request){service.forgotPassword(request);return ResponseEntity.ok(ApiResponse.success("If the email is registered and eligible, password reset instructions have been sent."));}
    @PostMapping("/verify-reset-otp")
    public ResponseEntity<ApiResponse<Void>> verifyReset(@Valid @RequestBody OtpRequest request){service.verifyResetOtp(request);return ResponseEntity.ok(ApiResponse.success("Reset OTP verified successfully."));}
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> reset(@Valid @RequestBody ResetPasswordRequest request){service.resetPassword(request);return ResponseEntity.ok(ApiResponse.success("Password reset successful."));}
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> change(@Valid @RequestBody ChangePasswordRequest request,Authentication authentication){service.changePassword(request,authentication);return ResponseEntity.ok(ApiResponse.success("Password changed successfully."));}
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthResponse>> me(Authentication authentication){return ResponseEntity.ok(ApiResponse.success("Authenticated user.",service.getAuthenticatedUser(authentication)));}
}
