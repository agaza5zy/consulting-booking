# Kết quả xác minh — 14/11/2026

Môi trường: Windows, Java 17, Node 22, Docker Desktop Linux Engine, MySQL 8.0.44. Lượt kiểm thử cuối chạy Maven trong container bằng `scripts/test-docker.ps1`, heap kiểm thử 512 MB; build và test chạy tuần tự để phù hợp bộ nhớ máy. Kiểm thử dùng MySQL thật; không thay bằng H2. Dữ liệu tải là dữ liệu Demo nhỏ trên cùng máy.

## Kiểm tra tự động

| Kiểm tra | Kết quả |
|---|---|
| `mvn verify` | **50/50 đạt**, 47 ca tích hợp + 3 ca thuần Java, không bỏ qua; báo cáo trong `backend/target/failsafe-reports` và `surefire-reports` |
| `npm run build` | TypeScript strict + Vite production build |
| `docker compose build backend frontend` | Hai image Maven/Java 17 và Node/Nginx dựng được |
| `docker compose up -d` | Backend, frontend, MailHog chạy; MySQL healthy |
| HTTP frontend | 200 tại cổng 5173 |
| OpenAPI | JSON 3.x, hơn 20 paths, truy cập có JWT |
| Dò thay đổi Git | `git diff --check` |

Các ca đối chiếu chi tiết nằm trong [BR-COVERAGE.md](BR-COVERAGE.md). Chạy `mvn test` riêng không chạy các ca IT: phải dùng `mvn verify`.

Ca BR-B4 đồng thời: 8 sinh viên cùng một slot, đúng **1 thành công, 7 lỗi SLOT_NOT_AVAILABLE**, database chỉ có một appointment. Có thêm INSERT bypass service bị UNIQUE generated column chặn. Ca BR-B1 với cùng sinh viên đặt 8 slot khác nhau: đúng **3 thành công, 5 lỗi MAX_ACTIVE_EXCEEDED**. Truy vấn phân trang được kiểm tra ngân sách tối đa 2 SQL (nội dung và count), có tên hai phía và slot, không tăng truy vấn theo số dòng trả về.

## Luồng HTTP và giao diện

Smoke qua HTTP thật kiểm tra: đăng nhập, buộc đổi mật khẩu, cấp GV và nhận email qua MailHog, sửa hồ sơ/lĩnh vực, công bố slot, sinh viên đặt lịch, upload/tải lại tệp PNG qua API bảo vệ, GV xác nhận, sinh viên hủy, kiểm tra trạng thái cuối và đọc OpenAPI. Nội dung, mật khẩu tạm và token không được in trong log script.

Giao diện đã kiểm tra ở viewport hẹp khoảng 305px và breakpoint desktop 1440px. Đã đăng nhập sinh viên, mở hồ sơ/lịch rảnh, chọn slot/hình thức, nhập chủ đề, gửi và thấy lịch PENDING được lưu trong danh sách. Không có lỗi JavaScript ngăn luồng. Cảnh báo `destroyOnClose` của Ant Design được thay bằng `destroyOnHidden`. Font giao diện dùng fallback hệ thống, không tải font từ dịch vụ ngoài.

Ảnh kiểm chứng (dữ liệu Demo): [danh sách lịch hẹn](images/appointments.jpg), [tìm giảng viên](images/lecturers.jpg). Các màn GV/ADMIN được build/typecheck và kiểm tra qua service/MockMvc; chưa có bộ E2E trình duyệt tự động cho mọi màn.

## Kiểm tra tải cục bộ

500 yêu cầu GET `/api/appointments?page=0&size=10` cùng lúc, dùng một JWT Demo, client Python chuẩn. Chạy sau luồng smoke, JVM đã xử lý các API nghiệp vụ. Không giả lập 500 tài khoản, không mô phỏng thời gian suy nghĩ hoặc truy cập WAN.

| Phép đo Docker qua IPv4 | Lượt đầu sau khởi động | Sau 30 yêu cầu làm ấm |
|---|---:|---:|
| Thành công | 500/500 HTTP 200 | 500/500 HTTP 200 |
| p50 | 1.224,4 ms | 472,1 ms |
| p95 | 2.149,1 ms | 705,3 ms |
| Lớn nhất | 2.306,1 ms | 769,5 ms |

Một thao tác đặt lịch trong smoke: **138,1 ms**. Lượt đầu có p95 vượt mục tiêu 2 giây; khi JVM đã ấm, p95 dưới 2 giây. Chưa bảo đảm mục tiêu này cho mọi trường hợp tải hoặc môi trường production.

Đã phát hiện sai số môi trường: Docker chỉ publish `127.0.0.1`, còn Python gọi `localhost` trên Windows mất khoảng 2 giây trước khi tới được IPv4. Cùng endpoint chưa đăng nhập `/api/me`: gọi `127.0.0.1` trả 401 trong 29,3 ms; `localhost` trả 401 trong 2.076,5 ms. Phép đo trước khi loại chi phí này có p95 khoảng 3,43–3,58 giây. Script mặc định dùng `127.0.0.1` để tránh đo thời gian fallback địa chỉ vào thời gian xử lý ứng dụng. Địa chỉ UI `localhost:5173` vẫn dùng được.

Những số liệu này xác minh một trường hợp tải đọc cục bộ, không phải chứng nhận SLA cho mọi màn hoặc 500 người dùng thật. Thao tác đặt lịch được chứng minh tranh chấp ở 8 yêu cầu, chưa chạy thử 500 thao tác ghi đồng thời trên dữ liệu production. Cần benchmark lại với dữ liệu, thiết bị, HTTPS và mạng của môi trường triển khai.

## Những phần cần cấu hình khi vận hành thật

- Domain, reverse proxy HTTPS và origin frontend thực tế.
- Secret JWT, mật khẩu database/bootstrap và SMTP thật.
- Cài cron backup hằng ngày, sao lưu volume uploads, thử phục hồi trên database riêng.
- Email chạy trong tiến trình theo đặc tả: không có hàng đợi bền để khôi phục email khi tiến trình bị tắt đột ngột sau commit.
- Vite còn cảnh báo chunk dùng chung lớn hơn 500 KB trước gzip; đã tách route và vendor. Build thành công, nhưng cần đo thời gian tải trang trên đường truyền triển khai.

## Xác minh chủ đề, lịch nhóm và dữ liệu mẫu ngày 04/12/2026

- Maven verify đạt **66/66 ca**, gồm 4 ca thuần Java và 62 ca tích hợp trên MySQL 8.0.44. Bao gồm tranh 3 chỗ với 10 sinh viên, kiểm tra trùng giờ và hạn mức giữa hai loại lịch, và hai lời mời nhóm trùng giờ.
- Flyway áp dụng V1–V5 trên database trống. Bài kiểm tra nâng cấp tạo dữ liệu lịch tại V2 rồi áp dụng V3–V5, đối chiếu snapshot cũ và xác nhận `uk_active_slot` vẫn chặn bản ghi trùng.
- `npm ci` và `npm run build` thành công. Vite cảnh báo một chunk lớn hơn 500 KB trước khi nén.
- Docker Compose build thành công bằng Java 17 và Node 22. Stack kiểm thử dùng volume mới, frontend trả HTTP 200 và tài khoản mẫu đăng nhập được với `.env` chưa có biến demo.
- Smoke HTTP chạy qua đặt, tải tệp, duyệt và hủy lịch cá nhân, đăng ký rồi hủy chủ đề, mời thành viên, chấp nhận và hủy lịch nhóm. Cùng một phiên xác thực được dùng trước và sau restart để so sánh số bản ghi mà không thêm lần đăng nhập vào nhật ký.
- Backend với `DEMO_DATA=false` khởi động trên schema trống. SQL trả 0 tài khoản demo, 0 lịch hẹn, 0 chủ đề và 0 thành viên. Test trên MySQL cũng kiểm tra profile `prod` từ chối nạp.
