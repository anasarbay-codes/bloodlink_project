-- Ensure the shared announcement and interaction migrations ran before V5.
SELECT id FROM blood_requests WHERE 1 = 0;
SELECT id FROM interactions WHERE 1 = 0;

CREATE TABLE reports (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  reporter_id BIGINT NOT NULL,
  target_type VARCHAR(16) COLLATE utf8mb4_bin NOT NULL,
  target_id BIGINT NOT NULL,
  reason VARCHAR(500) NOT NULL,
  status VARCHAR(12) COLLATE utf8mb4_bin NOT NULL DEFAULT 'PENDING',
  created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
  FOREIGN KEY (reporter_id) REFERENCES users (id),
  CHECK (target_type IN ('DONOR_PROFILE', 'BLOOD_REQUEST', 'USER')),
  CHECK (status IN ('PENDING', 'RESOLVED', 'DISMISSED')),
  CHECK (target_id > 0),
  CHECK (CHAR_LENGTH(TRIM(reason)) > 0),
  INDEX report_status_date (status, created_at, id),
  INDEX report_date (created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
