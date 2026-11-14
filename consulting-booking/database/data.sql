INSERT INTO system_configs(config_key,config_value,description) VALUES
('MAX_ACTIVE_PER_STUDENT','3','Số lịch đang hoạt động tối đa'),
('MIN_BOOK_HOURS','24','Số giờ đặt trước tối thiểu'),
('MAX_BOOK_DAYS','30','Số ngày đặt trước tối đa'),
('SLOT_MINUTES','30','Độ dài mỗi khung giờ (phút)'),
('CANCEL_BEFORE_HOURS','12','Hạn hủy trước giờ bắt đầu'),
('RESPOND_HOURS','24','Thời hạn phản hồi yêu cầu'),
('NO_SHOW_LIMIT','3','Ngưỡng vắng mặt'),
('BLOCK_DAYS','14','Số ngày khóa đặt lịch');
INSERT INTO departments(code,name) VALUES ('CNTT','Công nghệ thông tin'),('VT','Viễn thông'),('QTKD','Quản trị kinh doanh');
INSERT INTO consulting_fields(name,description) VALUES ('Học tập','Tư vấn kế hoạch và phương pháp học tập'),('Nghiên cứu khoa học','Đề tài, phương pháp và định hướng nghiên cứu'),('Nghề nghiệp','Định hướng nghề nghiệp và thực tập');
