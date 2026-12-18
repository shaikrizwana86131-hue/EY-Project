package com.skillsync.exception;
import org.springframework.http.HttpStatus;
public class SkillSyncException extends RuntimeException {
    private final HttpStatus status;
    public SkillSyncException(String message,HttpStatus status){super(message);this.status=status;}
    public HttpStatus getStatus(){return status;}
}
