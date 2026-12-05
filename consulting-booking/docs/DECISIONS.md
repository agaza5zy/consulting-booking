# Các quyết định triển khai

Đặc tả đính kèm là chuẩn nghiệp vụ. Người dùng đã yêu cầu triển khai toàn bộ trong một lượt, thay cho quy trình từng giai đoạn.

1. Phiên bản đặt lịch cá nhân có 12 bảng nghiệp vụ. Flyway có thêm bảng hạ tầng `flyway_schema_history`. Không tạo bảng token, bảng audit khác hay bảng sequence riêng.
2. Thêm `appointments.policy_snapshot VARCHAR(1000)` để lưu tám cấu hình tại thời điểm tạo lịch. Hạn phản hồi, hạn hủy, ngưỡng vắng và thời gian khóa của lịch cũ dùng bản chụp; yêu cầu mới dùng cấu hình mới. Khung giờ mới lấy `SLOT_MINUTES` hiện hành. Bản chụp là JSON do server ghi, client không được sửa.
3. Bộ đếm mã hằng năm dùng khóa nội bộ `SEQ_<năm>` trong `system_configs`, khóa pessimistic trong cùng transaction đặt lịch. API cấu hình chỉ cho đọc/sửa tám khóa nghiệp vụ. Mã có tối thiểu bốn chữ số thứ tự, tăng độ dài sau 9.999. Không quay vòng và không dùng `MAX(id)+1`.
4. Lặp tối đa 12 tuần tính cả tuần đầu: ngày cuối không sau `ngày đầu + 12 tuần - 1 ngày`. Các phần dư không đủ độ dài cấu hình được bỏ. Từng khung trùng/quá khứ được báo trong `skipped`; không tạo được khung nào trả 409.
5. Áp dụng đề xuất BR-D3: PENDING đã tới giờ bắt đầu cũng hết hạn. Mỗi lịch được xử lý bằng transaction riêng, khóa slot trước appointment, kiểm tra trạng thái lại sau khóa.
6. Mốc thời gian trong DB/API là giờ địa phương Việt Nam, ISO `yyyy-MM-dd'T'HH:mm:ss`, không kèm offset; giao diện hiển thị `dd/MM/yyyy HH:mm`. JWT dùng thời gian epoch UTC. Tất cả service dùng bean `Clock` qua `Time`.
7. Khoảng cấu hình được chốt như bảng bên dưới. `MIN_BOOK_HOURS` không vượt `MAX_BOOK_DAYS × 24`. Không buộc cấu hình hủy nhỏ hơn thời gian đặt trước vì đặc tả không quy định quan hệ này.
8. Bootstrap ADMIN bằng biến môi trường, không ghi tài khoản/mật khẩu thật vào migration. Chỉ tạo khi email chưa tồn tại. ADMIN/GV được cấp phải đổi mật khẩu; không có endpoint tự đăng ký GV/ADMIN.
9. Mật khẩu không có giới hạn tối đa nghiệp vụ mới. Để hỗ trợ mật khẩu UTF-8 dài hơn giới hạn 72 byte của BCrypt, đầu vào được SHA-256 → Base64 trước khi BCrypt với salt ngẫu nhiên. Hash DB vẫn là BCrypt; phải dùng `BcryptPasswordEncoder` của dự án để xác minh, không đối chiếu raw password trực tiếp bằng BCrypt thuần.
10. Chọn xuất Excel bằng Apache POI, không thêm thư viện PDF. Nhập `.xlsx`, cột số điện thoại nên định dạng Text để giữ số 0 đầu. Mỗi dòng hợp lệ commit độc lập; lỗi nghiệp vụ của một dòng không làm mất các dòng khác.
11. Tệp được tải lên gắn với lịch hẹn đã tạo; nếu upload thất bại, lịch vẫn còn và giao diện hướng dẫn tải lại ở chi tiết. Tên file UUID, lưu ngoài public, chỉ tải qua API có JWT và kiểm tra quyền. Tệp cũ chỉ xóa sau commit; file mới được dọn nếu transaction upload rollback.
12. JWT chỉ lưu trong `sessionStorage` phía trình duyệt; API không dùng cookie đăng nhập. Link khôi phục mang token trong fragment `#token=...`, không gửi token trên URL HTTP hoặc access log. Nginx access log không ghi query string; API reset nhận token trong JSON. Không dùng `dangerouslySetInnerHTML`, không nhận HTML cho nội dung hiển thị. CORS chỉ một origin cấu hình. Các endpoint OpenAPI cũng yêu cầu JWT.
13. Lọc thống kê theo thời điểm bắt đầu slot, `from` bao gồm, `to` không bao gồm. Khoa lấy theo khoa của giảng viên. Bộ chọn ngày giao diện tự chuyển ngày cuối thành 00:00 ngày tiếp theo. Tỷ lệ mẫu số 0 trả 0; điểm không có đánh giá trả null. Top tối đa 10 giảng viên có CONFIRMED/IN_PROGRESS/COMPLETED/NO_SHOW.
14. Khóa GV chỉ hủy PENDING/CONFIRMED có giờ bắt đầu từ hiện tại trở đi. Không áp hạn hủy của người dùng. Các slot được hủy bởi ADMIN chuyển CLOSED. Mở khóa tài khoản không tự mở lại slot.
15. Tài khoản và nội dung có hậu tố Demo do `scripts/smoke.py` tạo là dữ liệu phát triển. Bộ nạp tự động dùng tài khoản và mã riêng. MailHog là đích email cục bộ, không gửi thư ra người nhận thực.
16. Cột `users.phone` cho phép NULL: luồng ADMIN cấp/sửa/nhập tài khoản giữ khả năng để trống này. Nếu cung cấp SĐT phải đúng 10 chữ số và duy nhất. Luồng sinh viên tự đăng ký vẫn bắt buộc SĐT theo BR-A1.

| Khóa | Min | Max | Đơn vị |
|---|---:|---:|---|
| MAX_ACTIVE_PER_STUDENT | 1 | 100 | lịch |
| MIN_BOOK_HOURS | 1 | 720 | giờ |
| MAX_BOOK_DAYS | 1 | 365 | ngày |
| SLOT_MINUTES | 1 | 240 | phút |
| CANCEL_BEFORE_HOURS | 1 | 720 | giờ |
| RESPOND_HOURS | 1 | 720 | giờ |
| NO_SHOW_LIMIT | 1 | 100 | lần |
| BLOCK_DAYS | 1 | 365 | ngày |

## Buổi tư vấn theo chủ đề

- Địa điểm là chuỗi văn bản. Khi giảng viên để trống, hệ thống lấy địa điểm hoặc liên kết từ khung giờ đã chọn.
- Một buổi theo chủ đề giữ định danh khung giờ để tra cứu lịch sử. Sau khi hủy, khung giờ mở lại cho đặt lịch thông thường. Muốn mở một chủ đề khác, giảng viên dùng khung giờ khác.
- Thời hạn đăng ký và hủy lấy từ chính sách của buổi. Hạn mức lịch đang hoạt động lấy từ cấu hình hiện tại khi sinh viên đăng ký.
- Tỷ lệ lấp đầy lấy tổng đăng ký hợp lệ chia tổng sức chứa của các buổi chưa hủy. Tỷ lệ vắng mặt lấy số người vắng chia số người được điểm danh.

## Lịch nhóm và dữ liệu mẫu

- Lịch nhóm giữ `uk_active_slot`. Hàng thành viên chỉ tính vào hạn mức và kiểm tra trùng giờ khi ở trạng thái ACCEPTED. Khi nhận lời mời, hệ thống khóa hàng sinh viên để dùng chung cơ chế kiểm soát với đặt lịch cá nhân và theo chủ đề.
- Trưởng nhóm tự chấp nhận. Giảng viên được xác nhận lịch khi còn thành viên chưa phản hồi. Thành viên có thể rút trước hạn hủy và lịch của trưởng nhóm vẫn giữ nguyên.
- Khi giảng viên ghi vắng mặt, bộ đếm chỉ tăng cho trưởng nhóm. Chỉ trưởng nhóm gửi đánh giá. Thành viên đã chấp nhận đọc được kết quả và tải tài liệu.
- Flyway V3–V5 mở rộng schema ban đầu gồm 12 bảng. V1 và V2 giữ nguyên. JSON lịch cũ lấy mặc định 24 giờ, 12 giờ, 30 người và 6 người cho bốn khóa mới.
- Seeder dùng email `@ptit.demo` và mã hồ sơ riêng. Có 12 giảng viên và 31 sinh viên để bao phủ cả tài khoản chính lẫn tất cả địa chỉ được yêu cầu. Seeder ghi thông báo minh họa tại chỗ và giữ mật khẩu bootstrap quản trị riêng.

## Dọn lịch rảnh quá hạn

Giữ mặc định 30 ngày để giảng viên còn xem lại gần một tháng lịch rảnh. Hai khóa điều khiển vận hành được đọc khi job bắt đầu và nằm ngoài snapshot nghiệp vụ của từng lịch. Mỗi lô tối đa 200 ID theo thứ tự tăng dần, khóa lại từng slot trong giao dịch READ COMMITTED. Lô lỗi rollback, job tiếp tục với ID lớn hơn và thử lại các slot còn lại vào đêm sau. Nhật ký tổng kết được ghi một lần khi có xóa thành công. Nếu tiến trình dừng giữa chừng, các lô đã commit có thể chưa có dòng tổng kết.

Giao diện hiển thị chú thích chung về thời hạn của ADMIN. Ba slot OPEN mẫu đã qua được tạo cùng giao dịch khởi tạo hồ sơ giảng viên mẫu chính, nên khởi động lại sau khi dọn sẽ không tái tạo chúng. Các lịch và buổi chủ đề mẫu trong quá khứ tiếp tục giữ slot lịch sử.
