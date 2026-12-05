# Tệp triển khai

Các tệp khung rỗng Java/JSX cũ đã được thay bằng package `vn.edu.ptithcm.consulting` và React TypeScript. `database/schema.sql` là bản schema không có DROP, tương ứng Flyway V1. Các tệp triển khai mới/sửa:

- `.env.example`
- `README.md`
- `backend/.dockerignore`
- `backend/Dockerfile`
- `backend/pom.xml`
- `backend/src/main/java/vn/edu/ptithcm/consulting/ConsultingApplication.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/config/AppConfig.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/config/BootstrapAdmin.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/config/SecurityConfig.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/AdminController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/AppointmentController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/AuthController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/CatalogController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/NotificationController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/ProfileController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/controller/SlotController.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/dto/Requests.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/dto/Views.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/ActivityLog.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Appointment.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/AppointmentStatus.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/AvailabilitySlot.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/ConsultingField.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Department.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Feedback.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Lecturer.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Mode.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Notification.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Role.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/SlotStatus.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/Student.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/SystemConfig.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/User.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/entity/UserStatus.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/exception/BusinessException.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/exception/ErrorResponse.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/exception/GlobalExceptionHandler.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/ActivityLogRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/AppointmentRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/AvailabilitySlotRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/ConsultingFieldRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/DepartmentRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/FeedbackRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/LecturerRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/NotificationRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/StatsRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/StudentRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/SystemConfigRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/repository/UserRepository.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/scheduler/AppointmentJobs.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/security/Actor.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/security/BcryptPasswordEncoder.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/security/JwtFilter.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/security/JwtService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/AccountService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/AppointmentService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/AuditService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/AuthService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/CatalogService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/ConfigService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/EmailService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/FileService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/ImportService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/NotificationService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/ProfileService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/SlotService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/StatsService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/service/ViewService.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/util/Pages.java`
- `backend/src/main/java/vn/edu/ptithcm/consulting/util/Time.java`
- `backend/src/main/resources/ValidationMessages.properties`
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/db/migration/V1__schema.sql`
- `backend/src/main/resources/db/migration/V2__seed.sql`
- `backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java`
- `backend/src/test/java/vn/edu/ptithcm/consulting/MutableClock.java`
- `backend/src/test/java/vn/edu/ptithcm/consulting/SecurityTest.java`
- `compose.yaml`
- `database/data.sql`
- `database/schema.sql`
- `docs/BR-COVERAGE.md`
- `docs/DECISIONS.md`
- `docs/FILES.md`
- `docs/VERIFICATION.md`
- `docs/images/appointments.jpg`
- `docs/images/lecturers.jpg`
- `frontend/.dockerignore`
- `frontend/Dockerfile`
- `frontend/index.html`
- `frontend/nginx.conf`
- `frontend/package-lock.json`
- `frontend/package.json`
- `frontend/src/api/client.ts`
- `frontend/src/api/types.ts`
- `frontend/src/components/AppLayout.tsx`
- `frontend/src/components/Common.tsx`
- `frontend/src/hooks/useApi.ts`
- `frontend/src/hooks/useAuth.tsx`
- `frontend/src/main.tsx`
- `frontend/src/pages/AccountsPage.tsx`
- `frontend/src/pages/AppointmentsPage.tsx`
- `frontend/src/pages/AuthPages.tsx`
- `frontend/src/pages/AvailabilityPage.tsx`
- `frontend/src/pages/CatalogsPage.tsx`
- `frontend/src/pages/LecturersPage.tsx`
- `frontend/src/pages/NotificationsPage.tsx`
- `frontend/src/pages/ProfilePage.tsx`
- `frontend/src/pages/ReviewsPage.tsx`
- `frontend/src/pages/SettingsPage.tsx`
- `frontend/src/pages/StatsPage.tsx`
- `frontend/src/routes/AppRoutes.tsx`
- `frontend/src/routes/ProtectedRoute.tsx`
- `frontend/src/styles.css`
- `frontend/src/utils/format.ts`
- `frontend/tsconfig.json`
- `frontend/vite.config.ts`
- `scripts/backup.sh`
- `scripts/load_test.py`
- `scripts/restore.sh`
- `scripts/smoke.py`
- `scripts/start-dev.ps1`

- `scripts/test-docker.ps1`

Ngoài thư mục dự án: README.md gốc, .gitignore, .gitattributes và .github/workflows/ci.yml.

## Chủ đề, lịch nhóm và dữ liệu mẫu

| Tệp hoặc nhóm tệp | Trách nhiệm |
|---|---|
| `V3__topic_group_config.sql`, `V4__topic_sessions.sql`, `V5__appointment_members.sql` | Cấu hình, buổi theo chủ đề, đăng ký, đánh giá và thành viên |
| `TopicSessionService`, `TopicController`, `TopicJobs` | Vòng đời buổi chủ đề, API phân quyền, nhắc lịch và tự hủy |
| `GroupMembershipService`, `AppointmentService`, `AppointmentController`, `FileService` | Mời, phản hồi, giới hạn đặt lịch và quyền xem lịch nhóm |
| `DemoDataSeeder`, `application.yml`, `compose.yaml`, `.env.example` | Nạp tài khoản và lịch mẫu theo cấu hình |
| `TopicsPage.tsx`, `LecturersPage.tsx`, `AppointmentsPage.tsx`, `StatsPage.tsx`, `SettingsPage.tsx` | Màn chủ đề, chọn thành viên, phản hồi lời mời, thống kê và cấu hình |
| `BusinessRulesIT`, `ConfigPolicyTest`, `scripts/smoke.py` | Kiểm thử quy tắc, dữ liệu mẫu, snapshot cũ và luồng HTTP |

V6__expired_slot_cleanup.sql khai báo cấu hình và chỉ mục. SlotCleanupService thực hiện dọn theo lô, AppointmentJobs lập lịch, AvailabilitySlotRepository chọn ứng viên. SlotController và SlotService hỗ trợ includePast. AvailabilityPage và SettingsPage cung cấp công tắc xem lịch và cấu hình dọn. DemoDataSeeder tạo ví dụ lịch trống quá hạn. BusinessRulesIT và SlotSchedulerTest xác minh BR-K1–K8 và điều kiện tạo job.
