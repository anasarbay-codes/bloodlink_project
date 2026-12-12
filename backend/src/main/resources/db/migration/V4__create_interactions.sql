CREATE TABLE interactions (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  sender_id BIGINT NOT NULL,
  receiver_id BIGINT NOT NULL,
  blood_request_id BIGINT,
  type VARCHAR(12) COLLATE utf8mb4_0900_bin NOT NULL,
  status VARCHAR(9) COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'PENDING',
  message VARCHAR(500),
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  -- Normalize an absent request so it participates in uniqueness.
  pending_request_key BIGINT GENERATED ALWAYS AS (COALESCE(blood_request_id, 0)) STORED,
  -- MySQL permits multiple NULLs in a unique index, preserving final history.
  pending_marker TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'PENDING' THEN 1 ELSE NULL END) STORED,
  FOREIGN KEY (sender_id) REFERENCES users (id),
  FOREIGN KEY (receiver_id) REFERENCES users (id),
  FOREIGN KEY (blood_request_id) REFERENCES blood_requests (id),
  CHECK (sender_id <> receiver_id),
  CHECK (blood_request_id IS NULL OR blood_request_id > 0),
  CHECK (type IN ('SOLICITATION','OFFER')),
  CHECK (status IN ('PENDING','ACCEPTED','REJECTED','CANCELLED')),
  CHECK (type <> 'OFFER' OR blood_request_id IS NOT NULL),
  UNIQUE KEY interaction_pending_unique (type, sender_id, receiver_id, pending_request_key, pending_marker),
  INDEX interaction_sender_date (sender_id, created_at, id),
  INDEX interaction_receiver_date (receiver_id, created_at, id),
  INDEX interaction_request_status (blood_request_id, status, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE interaction_contact_shares (
  interaction_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  phone VARCHAR(30),
  contact_email VARCHAR(254),
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (interaction_id, user_id),
  FOREIGN KEY (interaction_id) REFERENCES interactions (id),
  FOREIGN KEY (user_id) REFERENCES users (id),
  CHECK (NULLIF(TRIM(phone), '') IS NOT NULL OR NULLIF(TRIM(contact_email), '') IS NOT NULL),
  INDEX contact_share_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
