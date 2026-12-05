# PTIT Connect — Hệ thống đặt lịch tư vấn

Spring Boot 3 / Java 17, React 18 / TypeScript, Ant Design 5 và MySQL 8. Giao diện tiếng Việt, múi giờ Asia/Ho_Chi_Minh. Có ba vai trò STUDENT, LECTURER, ADMIN.

## Chạy bằng Docker

Tại thư mục chứa `compose.yaml`:

```powershell
Copy-Item .env.example .env
docker compose up --build -d
docker compose logs -f backend
```

Chỉ sao chép `.env` khi chưa có; giữ các giá trị hiện tại nếu đã cấu hình. Đặt secret/mật khẩu riêng trước khi dùng ngoài môi trường phát triển.

| Thành phần | Địa chỉ mặc định |
|---|---|
| Giao diện | http://localhost:5173 |
| Backend | http://localhost:18080 |
| MailHog | http://localhost:18025 |
| SMTP giả | localhost:11025 |
| MySQL | localhost:13306 / database `consulting_booking` / user `consulting` |

ADMIN khởi tạo lấy từ `BOOTSTRAP_ADMIN_EMAIL` và `BOOTSTRAP_ADMIN_PASSWORD` trong `.env`. Giá trị mẫu chỉ dành cho phát triển: `admin@ptit.local` / `ChangeMe123`. Lần đăng nhập đầu bị buộc đổi mật khẩu. Đăng ký công khai chỉ tạo sinh viên. Giảng viên do ADMIN cấp; mật khẩu tạm xem trong MailHog.

Các cổng có thể đổi bằng `DB_PORT`, `SMTP_PORT`, `MAILHOG_PORT`, `BACKEND_PORT`, `FRONTEND_PORT`; khi đổi cổng frontend phải cập nhật cả `FRONTEND_ORIGIN`. Container backend vẫn dùng cổng 8080 và SMTP 1025 trên mạng nội bộ Compose. Không cần chạy `database/schema.sql` thủ công: Flyway tự tạo schema và dữ liệu cấu hình. Không dùng schema cũ có `audit_logs`/`password_reset_tokens` để khởi tạo.

## Dữ liệu mẫu và tài khoản

Docker Compose bật `DEMO_DATA` mặc định, kể cả khi `.env` cũ chưa có biến này. Khi chạy backend ngoài Compose, mặc định là tắt. Đặt `DEMO_DATA=false` để bỏ qua bước nạp. Profile `prod` từ chối khởi động nếu bật dữ liệu mẫu.

| Tài khoản | Vai trò | Mật khẩu phát triển |
|---|---|---|
| `admin@ptit.local` | Quản trị | `BOOTSTRAP_ADMIN_PASSWORD` trong `.env`, đổi ở lần đăng nhập đầu |
| `lecturer.demo@ptit.demo`, `gv01@ptit.demo` đến `gv11@ptit.demo` | Giảng viên | `DEMO_PASSWORD`, mặc định `DemoConnect2026` |
| `student.demo@ptit.demo`, `sv01@ptit.demo` đến `sv30@ptit.demo` | Sinh viên | `DEMO_PASSWORD`, mặc định `DemoConnect2026` |

Tài khoản và lịch mẫu được nhận diện bằng email và mã riêng. Khởi động lại bổ sung khung giờ rảnh của giảng viên mẫu khi sắp hết. Thay đổi `DEMO_PASSWORD` chỉ áp dụng cho tài khoản mới tạo. `sv29` có hai lần vắng mặt, `sv30` bị chặn đặt lịch và `gv11` bị khóa tài khoản.

Giảng viên mở buổi theo chủ đề trên một khung giờ còn trống. Sinh viên đăng ký để giữ chỗ và có thể gửi trước câu hỏi. Khi đặt lịch nhóm, trưởng nhóm chọn sinh viên muốn mời bằng tên hoặc mã. Lời mời nằm trong **Lịch hẹn của tôi → Lời mời nhóm**.

| Khóa cấu hình | Mặc định | Phạm vi |
|---|---:|---|
| `TOPIC_REGISTER_BEFORE_HOURS` | 24 giờ | 1–720 |
| `TOPIC_CANCEL_BEFORE_HOURS` | 12 giờ | 1–720 |
| `TOPIC_MAX_PARTICIPANTS` | 30 người | 2–200 |
| `GROUP_MAX_MEMBERS` | 6 người, gồm trưởng nhóm | 2–20 |

## Phát triển không build Docker image

Yêu cầu Java 17, Maven 3.6.3+, Node 22, Docker Desktop đang chạy.

Terminal 1 (PowerShell, tại thư mục dự án):

```powershell
.\scripts\start-dev.ps1
```

Terminal 2:

```powershell
cd frontend
npm ci
npm run dev -- --port 5173
```

Script đầu nạp `.env`, bật MySQL/MailHog và chạy Spring Boot ở `BACKEND_PORT` (18080). Vite proxy mặc định tới `http://localhost:18080`; đổi bằng biến `API_PROXY` nếu backend chạy cổng khác. Với shell khác, export các biến `.env` rồi chạy `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=18080` trong `backend`.

## Kiểm thử và build

```powershell
cd backend
mvn test
mvn verify
cd ../frontend
npm ci
npm run build
```

`mvn test`: kiểm thử bảo mật thuần Java. **`mvn verify` mới chạy đầy đủ Testcontainers/MySQL/MockMvc**, bao gồm cạnh tranh đặt lịch. Docker phải chạy; bộ test không bỏ qua khi thiếu Docker và không dùng H2 thay thế. Mỗi test đặt lại dữ liệu trong database MySQL tạm của Testcontainers, không chạm database phát triển. Các test mốc biên dùng `MutableClock` cố định. [Bảng BR → test](docs/BR-COVERAGE.md), [kết quả xác minh](docs/VERIFICATION.md).

Trên máy ít RAM, chạy test và build image tuần tự. JVM kiểm thử giới hạn heap 512 MB; backend Compose giới hạn heap 512 MB và bộ nhớ container 1 GB. Có thể dừng backend/frontend bằng `docker compose stop backend frontend` khi chạy Testcontainers để giảm lượng RAM đồng thời.

Nếu JVM Windows không còn đủ bộ nhớ native, có thể chạy `.\scripts\test-docker.ps1` tại thư mục dự án. Script chạy Maven trong container, dùng socket Docker để Testcontainers tạo MySQL riêng và lưu báo cáo vào cùng thư mục `backend/target`. Đây là mô hình [chạy Testcontainers trong container được hỗ trợ chính thức](https://java.testcontainers.org/supported_docker_environment/continuous_integration/dind_patterns/); chỉ chạy với mã nguồn tin cậy vì container kiểm thử được truy cập Docker daemon.

Smoke HTTP thật, dữ liệu Demo và email cục bộ (sau khi ứng dụng đã chạy):

```powershell
python scripts/smoke.py
# Thêm kiểm tra tải 500 yêu cầu đọc đồng thời:
$env:RUN_LOAD='1'
python scripts/smoke.py
Remove-Item Env:RUN_LOAD
```

Smoke dùng tài khoản mẫu sẵn có khi seeder đã chạy. Khi tắt seeder, script tạo tài khoản kiểm thử riêng và đọc mật khẩu tạm từ MailHog. Smoke kiểm tra đặt lịch, tệp đính kèm, xác nhận, hủy, OpenAPI và dữ liệu chủ đề/lịch nhóm khi có mẫu. Mỗi lần chạy lưu lịch thử đã hủy. Khi bật dữ liệu mẫu, smoke còn đăng ký rồi hủy chủ đề và kiểm tra lời mời nhóm qua HTTP.

`load_test.py` cũng chạy riêng được với `LOAD_TOKEN` trong biến môi trường; không đưa token vào tham số dòng lệnh. Kết quả là phép đo đọc danh sách, không đại diện mọi luồng ghi hay dữ liệu production.

Script kiểm tra mặc định dùng `127.0.0.1:18080`: Python gọi `localhost` tới cổng Docker bind IPv4 trên Windows có thể tốn thêm thời gian fallback địa chỉ. [Kết quả và giới hạn phép đo](docs/VERIFICATION.md).

## API và kiến trúc

Mã Java nằm trong `vn.edu.ptithcm.consulting`. Controller nhận/validate DTO, service giữ transaction và nghiệp vụ, repository truy cập dữ liệu. Không trả entity. Lỗi chuẩn `{timestamp,status,errorCode,message,details,path}`. Phân trang `{content,page,size,totalElements,totalPages}`, mặc định 10, tối đa 100, sort theo danh sách thuộc tính cho phép.

| Nhóm | Endpoint chính |
|---|---|
| Xác thực | `POST /api/auth/register`, `/login`, `/forgot-password`, `/reset-password`, `/change-password` |
| Hồ sơ | `GET/PUT /api/me` |
| Giảng viên | `GET /api/lecturers`, `/{id}`, `/{id}/slots`, `/{id}/feedbacks` |
| Lịch rảnh GV | `GET/POST /api/lecturer/slots`, `PATCH/DELETE /api/lecturer/slots/{id}` |
| Lịch hẹn | `GET/POST /api/appointments`, `GET /{id}`; `POST /{id}/decision`, `/cancel`, `/result`, `/feedback` |
| Khám phá chủ đề | `GET /api/topics`, `GET /api/topics/{id}`, `GET /api/topics/mine` |
| Đăng ký chủ đề | `POST /api/topics/{id}/register`, `/unregister`, `/feedback` |
| Quản lý chủ đề | `GET /api/admin/topics`, `GET/POST /api/lecturer/topics`, `GET /api/lecturer/topics/{id}`, `POST /{id}/cancel`, `/{id}/result` |
| Lịch nhóm | `POST /api/appointments` với `memberCodes`, `GET /api/appointments?groupOnly=true` |
| Lời mời nhóm | `GET /api/appointments/group-candidates?q=…`, `GET /api/appointments/group-invitations`, `POST /api/appointments/{id}/group-response` với `ACCEPT`, `DECLINE` hoặc `WITHDRAW` || Tài liệu | `POST/GET /api/appointments/{id}/attachment` (multipart field `file` khi upload) |
| Thông báo | `GET /api/notifications`, `/unread`; `PATCH /api/notifications/{id}/read` |
| Tài khoản ADMIN | `GET/POST /api/admin/users`, `PUT /{id}`, `PATCH /{id}/status`, `POST /{id}/unblock`, `/import`; `GET /template` |
| Danh mục | `GET /api/departments`, `/api/fields`; `POST/PUT/DELETE /api/admin/departments`, `/api/admin/fields` |
| Cấu hình | `GET /api/admin/configs`, `PUT /api/admin/configs/{key}` |
| Thống kê | `GET /api/admin/stats`, `/export`; `GET /api/lecturer/stats`, `/export` |

OpenAPI JSON tại `GET /v3/api-docs`, yêu cầu `Authorization: Bearer <JWT>`. Swagger UI được cài tại `/swagger-ui.html`; các tài nguyên tài liệu cũng được bảo vệ, nên truy cập bằng client/proxy có gắn Bearer header. Có thể tải JSON bằng client đã đăng nhập rồi nhập vào công cụ OpenAPI. Bốn API auth công khai là ngoại lệ duy nhất; API khác không có JWT trả 401. Tham số chính xác, DTO, enums và multipart nằm trong OpenAPI sinh từ mã.

Luồng đặt lịch khóa slot trước, kiểm tra lần lượt BR-B1, khóa sinh viên để chống vượt giới hạn giữa các slot, và có UNIQUE `uk_active_slot` ở MySQL. Mọi thay đổi trạng thái khóa slot rồi appointment. Thông báo được ghi trong transaction; email dùng `@Async` + `@TransactionalEventListener(AFTER_COMMIT)`. Lỗi SMTP chỉ ghi tên loại lỗi. Scheduler kiểm tra hết hạn mỗi 5 phút, chuyển trạng thái và nhắc lịch mỗi phút. Lúc 02:30 giờ Việt Nam, hệ thống dọn khung OPEN/CLOSED đã hết hạn giữ lại và chưa từng được dùng. ADMIN chỉnh `SLOT_RETENTION_DAYS` (mặc định 30 ngày, từ 1 đến 365) hoặc tắt `SLOT_CLEANUP_ENABLED` (mặc định 1, tắt bằng 0) trong Quy định đặt lịch. Tệp lưu ngoài public trong volume `uploads`, không có URL công khai.

[Các quyết định và giới hạn cấu hình](docs/DECISIONS.md). [Danh sách tệp](docs/FILES.md). Các giá trị cấu hình nghiệp vụ chỉ đọc qua `ConfigService`; giá trị mặc định nằm trong Flyway V2.

## Nhập tài khoản và xuất báo cáo

ADMIN tải mẫu `.xlsx` ở màn Tài khoản. Thứ tự cột: `email, fullName, phone, role, code, className, departmentId`. `role` là STUDENT hoặc LECTURER, `departmentId` là ID khoa hoặc trống. Mỗi dòng hợp lệ có transaction riêng; dòng lỗi trả `{row,reason}`. Giữ cột phone ở định dạng Text; khi ADMIN cấp/nhập tài khoản có thể để trống theo schema nullable. Sinh viên tự đăng ký luôn phải nhập SĐT. Mật khẩu tạm gửi sau commit.

Thống kê hỗ trợ tuần/tháng/khoa/lĩnh vực, khoa và khoảng ngày, top giảng viên; xuất `.xlsx`. Điểm trung bình tính bằng truy vấn tổng hợp, không lưu cột tổng hợp dễ lệch.

## Sao lưu và phục hồi

Trên Linux/WSL hoặc Git Bash có Docker CLI:

```sh
sh scripts/backup.sh
# Phục hồi bản sao đã chọn (ghi đè dữ liệu database hiện tại):
sh scripts/restore.sh /absolute/path/consulting_YYYYMMDD_HHMMSS.sql.gz
```

Backup dùng `mysqldump --single-transaction`, ghi `.sql.gz` trong `backups/`, chỉ đổi tên đích sau khi dump/nén thành công. Script phục hồi dừng backend, giải nén thành công rồi mới import, sau đó bật backend. Nếu import lỗi, backend vẫn dừng để tránh ghi tiếp vào dữ liệu chưa hoàn chỉnh; kiểm tra lỗi rồi phục hồi lại trước khi bật.

Lịch hằng ngày lúc 02:00 Việt Nam bằng cron trên host có múi giờ Asia/Ho_Chi_Minh:

```cron
0 2 * * * cd /srv/consulting-booking && /bin/sh scripts/backup.sh >> /srv/consulting-booking/backups/cron.log 2>&1
```

Tạo thư mục `backups` trước khi cài cron; sao chép bản sao sang nơi lưu độc lập theo chính sách vận hành. Backup database không chứa tệp đính kèm: phải sao lưu đồng thời volume `ptit-consulting_uploads`, giữ cặp dữ liệu/tệp tương ứng. Không dùng `docker compose down -v` nếu cần giữ dữ liệu. Kiểm thử phục hồi trên một database riêng trước khi dùng cho dữ liệu thật.

## Vận hành và giới hạn xác minh

Compose là môi trường phát triển, bind cổng vào loopback. Tắt `DEMO_DATA` khi triển khai production. Production cần reverse proxy HTTPS, origin chính xác, secret riêng, SMTP thật (`SMTP_HOST/PORT/USER/PASSWORD/AUTH/TLS`), volume lưu bền và lịch backup đã cài. Không commit `.env`, uploads, mật khẩu hay JWT. Không có SSO, thanh toán, push, app mobile hoặc tự tạo phòng họp.

Email được gửi bất đồng bộ trong tiến trình theo đặc tả; không có hàng đợi bền nếu tiến trình bị tắt đột ngột ngay sau commit. Phép đo tải cục bộ dùng dữ liệu nhỏ; cần kiểm tra tải với dữ liệu và phần cứng triển khai thực tế để xác nhận SLA. Không có kiểm thử tự động toàn bộ trình duyệt; đã kiểm tra thủ công luồng sinh viên trên giao diện và dùng MockMvc cho API/RBAC.

Tham khảo chính thức về [Spring Boot 3.5 / Java 17](https://docs.spring.io/spring-boot/3.5/system-requirements.html), [Testcontainers](https://docs.spring.io/spring-boot/3.5/reference/testing/testcontainers.html), [springdoc 2.x cho Spring Boot 3](https://springdoc.org/v2/).
