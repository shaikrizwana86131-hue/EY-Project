package com.skillsync.exception;
import com.skillsync.dto.ApiResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(SkillSyncException.class)
    public ResponseEntity<ApiResponse<Void>> handle(SkillSyncException exception){
        return ResponseEntity.status(exception.getStatus()).body(ApiResponse.failure(exception.getMessage()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String,String>>> validation(MethodArgumentNotValidException exception){
        Map<String,String> errors=new LinkedHashMap<>();
        for(FieldError error:exception.getBindingResult().getFieldErrors()) errors.putIfAbsent(error.getField(),error.getDefaultMessage());
        return ResponseEntity.badRequest().body(new ApiResponse<>(false,"Validation failed",errors));
    }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> maxUpload(MaxUploadSizeExceededException exception){
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(ApiResponse.failure("Uploaded file exceeds the maximum allowed size of 10 MB."));
    }
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> missingPart(MissingServletRequestPartException exception){
        return ResponseEntity.badRequest().body(ApiResponse.failure("Required upload part is missing: " + exception.getRequestPartName()));
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> accessDenied(AccessDeniedException exception){
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.failure("You do not have permission to access this resource."));
    }
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> badCredentials(BadCredentialsException exception){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.failure("Email or password is incorrect."));
    }
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> disabled(DisabledException exception){
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.failure("Please verify your email before logging in."));
    }
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ApiResponse<Void>> locked(LockedException exception){
        return ResponseEntity.status(HttpStatus.LOCKED).body(ApiResponse.failure("The account is temporarily locked after repeated failed logins."));
    }
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> authentication(AuthenticationException exception){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.failure("Authentication is required."));
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> database(DataIntegrityViolationException exception){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.failure("The request conflicts with existing account data."));
    }
}
