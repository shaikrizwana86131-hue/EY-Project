ALTER TABLE email_verifications
    MODIFY COLUMN otp_hash VARCHAR(64) NOT NULL;

ALTER TABLE password_reset_tokens
    MODIFY COLUMN otp_hash VARCHAR(64) NOT NULL;
