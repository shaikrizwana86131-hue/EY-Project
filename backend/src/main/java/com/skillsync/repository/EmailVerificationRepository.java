package com.skillsync.repository;
import com.skillsync.entity.EmailVerification;
import com.skillsync.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface EmailVerificationRepository extends JpaRepository<EmailVerification,Long> {
    Optional<EmailVerification> findByUser(User user);
}
