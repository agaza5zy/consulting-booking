-- =====================================================================
--  HỆ THỐNG ĐẶT LỊCH TƯ VẤN VỚI GIẢNG VIÊN - schema.sql
--  MySQL 8.0.16+ (cần bản này trở lên để CHECK có hiệu lực)
--  Chạy file này TRƯỚC, sau đó mới chạy data.sql.
--  Lưu ý: file xóa và tạo lại toàn bộ bảng -> chỉ dùng cho môi trường dev.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS consulting_booking
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE consulting_booking;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- Xóa bảng theo thứ tự ngược để chạy lại file được nhiều lần
DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS system_configs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS feedbacks;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS availability_slots;
DROP TABLE IF EXISTS lecturer_fields;
DROP TABLE IF EXISTS consulting_fields;
DROP TABLE IF EXISTS lecturers;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS departments;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 1. departments - Khoa / bộ môn (Bảng 3.9)
-- ---------------------------------------------------------------------
CREATE TABLE departments (
    id          INT          NOT NULL AUTO_INCREMENT,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_departments_code (code)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. users - Tài khoản dùng chung cho mọi vai trò (Bảng 3.8)
--    Bổ sung so với báo cáo:
--      failed_login_count, locked_until : đăng nhập sai 5 lần khóa 15 phút
--      must_change_password             : giảng viên phải đổi mật khẩu lần đầu
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    email                VARCHAR(100) NOT NULL,
    password_hash        VARCHAR(255) NOT NULL,
    full_name            VARCHAR(100) NOT NULL,
    phone                VARCHAR(10)  NULL,
    role                 ENUM('STUDENT','LECTURER','ADMIN') NOT NULL,
    status               ENUM('ACTIVE','LOCKED') NOT NULL DEFAULT 'ACTIVE',
    avatar_url           VARCHAR(255) NULL,
    failed_login_count   INT          NOT NULL DEFAULT 0,
    locked_until         DATETIME     NULL,
    must_change_password BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_email (email),
    UNIQUE KEY uq_users_phone (phone),
    CONSTRAINT chk_users_phone CHECK (phone IS NULL OR phone REGEXP '^[0-9]{10}$')
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. students - Thông tin riêng của sinh viên, 1-1 với users (Bảng 3.10)
-- ---------------------------------------------------------------------
CREATE TABLE students (
    user_id               BIGINT      NOT NULL,
    student_code          VARCHAR(20) NOT NULL,
    class_name            VARCHAR(30) NULL,
    department_id         INT         NULL,
    no_show_count         INT         NOT NULL DEFAULT 0,
    booking_blocked_until DATETIME    NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_students_code (student_code),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_students_department FOREIGN KEY (department_id)
        REFERENCES departments (id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. lecturers - Thông tin riêng của giảng viên, 1-1 với users (Bảng 3.11)
-- ---------------------------------------------------------------------
CREATE TABLE lecturers (
    user_id        BIGINT       NOT NULL,
    lecturer_code  VARCHAR(20)  NOT NULL,
    department_id  INT          NULL,
    academic_title VARCHAR(50)  NULL,
    office_room    VARCHAR(50)  NULL,
    bio            VARCHAR(500) NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_lecturers_code (lecturer_code),
    CONSTRAINT fk_lecturers_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_lecturers_department FOREIGN KEY (department_id)
        REFERENCES departments (id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. consulting_fields - Lĩnh vực tư vấn (Bảng 3.12)
--    Bổ sung is_active: lĩnh vực đã dùng thì chỉ ẩn, không xóa
-- ---------------------------------------------------------------------
CREATE TABLE consulting_fields (
    id          INT          NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uq_consulting_fields_name (name)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. lecturer_fields - Lĩnh vực giảng viên nhận tư vấn, N-N (Bảng 3.13)
-- ---------------------------------------------------------------------
CREATE TABLE lecturer_fields (
    lecturer_id BIGINT NOT NULL,
    field_id    INT    NOT NULL,
    PRIMARY KEY (lecturer_id, field_id),
    CONSTRAINT fk_lf_lecturer FOREIGN KEY (lecturer_id)
        REFERENCES lecturers (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_lf_field FOREIGN KEY (field_id)
        REFERENCES consulting_fields (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. availability_slots - Khung giờ rảnh do giảng viên tạo (Bảng 3.14)
--    OPEN = Trống | HELD = Đang giữ chỗ | BOOKED = Đã đặt | CLOSED = Đã đóng
--    Trạng thái "Đã qua" được suy ra từ end_time < NOW(), không lưu riêng.
-- ---------------------------------------------------------------------
CREATE TABLE availability_slots (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    lecturer_id  BIGINT       NOT NULL,
    start_time   DATETIME     NOT NULL,
    end_time     DATETIME     NOT NULL,
    mode         ENUM('OFFLINE','ONLINE','BOTH') NOT NULL,
    location     VARCHAR(100) NULL,
    meeting_link VARCHAR(255) NULL,
    status       ENUM('OPEN','HELD','BOOKED','CLOSED') NOT NULL DEFAULT 'OPEN',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    -- Một giảng viên không thể có hai khung giờ bắt đầu cùng lúc
    UNIQUE KEY uq_slots_lecturer_start (lecturer_id, start_time),
    KEY idx_slots_lecturer_start (lecturer_id, start_time),
    KEY idx_slots_status_start (status, start_time),
    CONSTRAINT chk_slots_time CHECK (end_time > start_time),
    CONSTRAINT fk_slots_lecturer FOREIGN KEY (lecturer_id)
        REFERENCES lecturers (user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. appointments - Lịch hẹn tư vấn (Bảng 3.15)
--    active_slot_id: cột sinh tự động, có giá trị khi lịch hẹn còn giữ khung giờ
--    (không phải REJECTED/EXPIRED/CANCELLED). UNIQUE trên cột này là lớp bảo vệ
--    cuối cùng của CSDL: một khung giờ chỉ gắn với tối đa một lịch hẹn đang hoạt động,
--    kể cả khi code ứng dụng bị lỗi.
-- ---------------------------------------------------------------------
CREATE TABLE appointments (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    code           VARCHAR(20)   NOT NULL,
    student_id     BIGINT        NOT NULL,
    lecturer_id    BIGINT        NOT NULL,
    slot_id        BIGINT        NOT NULL,
    field_id       INT           NULL,
    topic          VARCHAR(200)  NOT NULL,
    description    VARCHAR(1000) NULL,
    attachment_url VARCHAR(255)  NULL,
    mode           ENUM('OFFLINE','ONLINE') NOT NULL,
    status         ENUM('PENDING','CONFIRMED','REJECTED','EXPIRED','CANCELLED',
                        'IN_PROGRESS','COMPLETED','NO_SHOW') NOT NULL DEFAULT 'PENDING',
    reject_reason  VARCHAR(255)  NULL,
    cancel_reason  VARCHAR(255)  NULL,
    cancelled_by   BIGINT        NULL,
    result_note    VARCHAR(1000) NULL,
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME      NULL ON UPDATE CURRENT_TIMESTAMP,
    active_slot_id BIGINT GENERATED ALWAYS AS (
        CASE WHEN status IN ('REJECTED','EXPIRED','CANCELLED') THEN NULL ELSE slot_id END
    ) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_appointments_code (code),
    UNIQUE KEY uq_appointments_active_slot (active_slot_id),
    KEY idx_appointments_student_status (student_id, status),
    KEY idx_appointments_lecturer_status (lecturer_id, status),
    KEY idx_appointments_status_created (status, created_at),
    CONSTRAINT fk_appointments_student FOREIGN KEY (student_id)
        REFERENCES students (user_id),
    CONSTRAINT fk_appointments_lecturer FOREIGN KEY (lecturer_id)
        REFERENCES lecturers (user_id),
    CONSTRAINT fk_appointments_slot FOREIGN KEY (slot_id)
        REFERENCES availability_slots (id),
    CONSTRAINT fk_appointments_field FOREIGN KEY (field_id)
        REFERENCES consulting_fields (id) ON DELETE SET NULL,
    CONSTRAINT fk_appointments_cancelled_by FOREIGN KEY (cancelled_by)
        REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. feedbacks - Đánh giá buổi tư vấn, 1-1 với appointments (Bảng 3.16)
-- ---------------------------------------------------------------------
CREATE TABLE feedbacks (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT       NOT NULL,
    rating         TINYINT      NOT NULL,
    comment        VARCHAR(500) NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_feedbacks_appointment (appointment_id),
    CONSTRAINT chk_feedbacks_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT fk_feedbacks_appointment FOREIGN KEY (appointment_id)
        REFERENCES appointments (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. notifications - Thông báo gửi đến người dùng (Bảng 3.17)
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    user_id        BIGINT       NOT NULL,
    appointment_id BIGINT       NULL,
    type           VARCHAR(30)  NOT NULL,   -- NEW_REQUEST, CONFIRMED, REJECTED, CANCELLED, EXPIRED, REMINDER, BLOCKED...
    title          VARCHAR(150) NOT NULL,
    content        VARCHAR(500) NULL,
    is_read        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_notifications_user_read (user_id, is_read, created_at),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_appointment FOREIGN KEY (appointment_id)
        REFERENCES appointments (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 11. system_configs - Cấu hình quy định của hệ thống (Bảng 3.18)
-- ---------------------------------------------------------------------
CREATE TABLE system_configs (
    config_key   VARCHAR(50)  NOT NULL,
    config_value VARCHAR(100) NOT NULL,
    description  VARCHAR(255) NULL,
    PRIMARY KEY (config_key)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 12. password_reset_tokens - Token quên mật khẩu, hiệu lực 30 phút
--     (BỔ SUNG, báo cáo chưa có)
--     Chỉ lưu bản băm của token, không lưu token gốc.
-- ---------------------------------------------------------------------
CREATE TABLE password_reset_tokens (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    token_hash VARCHAR(100) NOT NULL,
    expires_at DATETIME     NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_prt_token (token_hash),
    KEY idx_prt_user (user_id),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 13. audit_logs - Nhật ký hoạt động 
--     Ghi: đăng nhập, đổi trạng thái lịch hẹn, thay đổi cấu hình...
-- ---------------------------------------------------------------------
CREATE TABLE audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NULL,
    action      VARCHAR(50)  NOT NULL,      -- LOGIN, APPOINTMENT_CONFIRM, CONFIG_UPDATE...
    target_type VARCHAR(30)  NULL,          -- APPOINTMENT, USER, CONFIG...
    target_id   VARCHAR(50)  NULL,
    detail      VARCHAR(500) NULL,
    ip_address  VARCHAR(45)  NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_audit_user_time (user_id, created_at),
    KEY idx_audit_action_time (action, created_at),
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB;