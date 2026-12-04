CREATE TABLE topic_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    lecturer_id BIGINT NOT NULL,
    slot_id BIGINT NOT NULL UNIQUE,
    field_id INT NULL,
    topic VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    tags VARCHAR(200),
    mode ENUM('OFFLINE','ONLINE') NOT NULL,
    location VARCHAR(100),
    meeting_link VARCHAR(255),
    min_participants INT NOT NULL DEFAULT 1,
    max_participants INT NOT NULL,
    registration_deadline DATETIME NOT NULL,
    status ENUM('OPEN','FULL','CANCELLED','IN_PROGRESS','COMPLETED') NOT NULL,
    cancel_reason VARCHAR(255),
    result_note VARCHAR(1000),
    follow_up_note VARCHAR(1000),
    reminder_24h_sent BOOLEAN NOT NULL DEFAULT FALSE,
    reminder_1h_sent BOOLEAN NOT NULL DEFAULT FALSE,
    policy_snapshot VARCHAR(1000) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_topic_lecturer FOREIGN KEY (lecturer_id) REFERENCES lecturers(user_id),
    CONSTRAINT fk_topic_slot FOREIGN KEY (slot_id) REFERENCES availability_slots(id),
    CONSTRAINT fk_topic_field FOREIGN KEY (field_id) REFERENCES consulting_fields(id),
    CONSTRAINT ck_topic_capacity CHECK (min_participants BETWEEN 1 AND max_participants AND max_participants <= 200),
    INDEX ix_topic_status_deadline (status, registration_deadline)
);

CREATE TABLE topic_registrations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    topic_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status ENUM('REGISTERED','CANCELLED','ATTENDED','NO_SHOW') NOT NULL,
    question VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uq_topic_student UNIQUE (topic_session_id, student_id),
    CONSTRAINT fk_registration_topic FOREIGN KEY (topic_session_id) REFERENCES topic_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_registration_student FOREIGN KEY (student_id) REFERENCES students(user_id),
    INDEX ix_registration_student_status (student_id, status),
    INDEX ix_registration_topic_status (topic_session_id, status)
);

CREATE TABLE topic_feedbacks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    registration_id BIGINT NOT NULL UNIQUE,
    rating TINYINT NOT NULL,
    comment VARCHAR(500),
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_topic_feedback_registration FOREIGN KEY (registration_id) REFERENCES topic_registrations(id) ON DELETE CASCADE,
    CONSTRAINT ck_topic_rating CHECK (rating BETWEEN 1 AND 5)
);

ALTER TABLE notifications
    ADD COLUMN topic_session_id BIGINT NULL,
    ADD CONSTRAINT fk_notification_topic FOREIGN KEY (topic_session_id) REFERENCES topic_sessions(id) ON DELETE CASCADE;
