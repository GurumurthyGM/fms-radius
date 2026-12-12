-- Admin portal users (Spring Security). Not read by FreeRADIUS.
-- Passwords are BCrypt hashes ("{bcrypt}$2a$..." via DelegatingPasswordEncoder).
CREATE TABLE IF NOT EXISTS admin_user (
  id            BIGINT NOT NULL AUTO_INCREMENT,
  username      VARCHAR(64) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role          VARCHAR(16) NOT NULL,
  enabled       BOOLEAN NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
