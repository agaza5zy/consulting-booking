INSERT INTO system_configs(config_key,config_value,description) VALUES
('SLOT_CLEANUP_ENABLED','1','Tự động dọn lịch rảnh quá hạn'),
('SLOT_RETENTION_DAYS','30','Giữ lịch rảnh đã qua (ngày)');

CREATE INDEX ix_slots_cleanup ON availability_slots(status,end_time);
