package com.skillsync.repository;
import com.skillsync.entity.PasswordResetToken;
import com.skillsync.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken,Long> {
    Optional<PasswordResetToken> findTopByUserOrderByCreatedAtDesc(User user);
}
