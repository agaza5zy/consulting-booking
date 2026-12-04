ALTER TABLE appointments ADD COLUMN is_group BOOLEAN NOT NULL DEFAULT FALSE;
CREATE TABLE appointment_members (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    appointment_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    role ENUM('LEADER','MEMBER') NOT NULL,
    status ENUM('INVITED','ACCEPTED','DECLINED','REMOVED') NOT NULL,
    created_at DATETIME NOT NULL,
    responded_at DATETIME NULL,
    UNIQUE KEY uq_appointment_member (appointment_id, student_id),
    INDEX ix_group_member_student_status (student_id,status,appointment_id),
    CONSTRAINT fk_group_member_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE,
    CONSTRAINT fk_group_member_student FOREIGN KEY (student_id) REFERENCES students(user_id)
);
