package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.domain.Pageable;
import jakarta.validation.Validator;
import java.security.SecureRandom;
import java.util.*;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.util.Time;
@Service @RequiredArgsConstructor
public class AccountService {
 private final TopicSessionService topics;
 private final UserRepository users; private final StudentRepository students; private final LecturerRepository lecturers; private final DepartmentRepository departments; private final AvailabilitySlotRepository slots;
 private final AppointmentService appointments; private final PasswordEncoder passwords; private final NotificationService notifications; private final AuditService audit; private final ViewService views; private final Time time; private final Validator validator;
 @Transactional public UserView create(Long actor,Account r) {
  var errors=validator.validate(r); if(!errors.isEmpty()) throw BusinessException.bad("INVALID_ACCOUNT","Thông tin tài khoản không hợp lệ: "+errors.iterator().next().getPropertyPath());
  if(r.role()!=Role.ADMIN&&(r.code()==null||r.code().isBlank())) throw BusinessException.bad("CODE_REQUIRED","Vui lòng nhập mã sinh viên hoặc mã giảng viên");
  String email=r.email().trim().toLowerCase(Locale.ROOT);
  if(users.existsByEmail(email)||(r.phone()!=null&&users.existsByPhone(r.phone()))||(r.role()==Role.STUDENT&&students.existsByStudentCode(r.code()))||(r.role()==Role.LECTURER&&lecturers.existsByLecturerCode(r.code()))) throw BusinessException.conflict("DUPLICATE_ACCOUNT","Email, mã tài khoản hoặc số điện thoại đã được sử dụng");
  if(r.departmentId()!=null&&!departments.existsById(r.departmentId())) throw BusinessException.missing();
  byte[] random=new byte[18]; new SecureRandom().nextBytes(random); String temporary="Pt1"+Base64.getUrlEncoder().withoutPadding().encodeToString(random);
  var u=new User(); u.email=email; u.fullName=r.fullName().trim(); u.phone=r.phone(); u.role=r.role(); u.passwordHash=passwords.encode(temporary); u.mustChangePassword=r.role()!=Role.STUDENT; u.createdAt=time.now(); users.saveAndFlush(u);
  if(r.role()==Role.STUDENT) { var s=new Student(); s.id=u.id; s.studentCode=r.code().trim(); s.className=r.className(); s.departmentId=r.departmentId(); students.saveAndFlush(s); }
  if(r.role()==Role.LECTURER) { var l=new Lecturer(); l.id=u.id; l.lecturerCode=r.code().trim(); l.departmentId=r.departmentId(); lecturers.saveAndFlush(l); }
  notifications.email(email,"Tài khoản tư vấn PTIT", "Tài khoản: "+email+"\nMật khẩu tạm: "+temporary+"\nVui lòng đổi mật khẩu sau khi đăng nhập."); audit.log(actor,"ACCOUNT_CREATED","USER",u.id,"Cấp tài khoản "+u.role); return views.user(u);
 }
 @Transactional public UserView edit(Long actor,Long id,AccountEdit r) {
  var u=users.lock(id).orElseThrow(BusinessException::missing); u.fullName=r.fullName().trim(); u.phone=r.phone(); u.updatedAt=time.now();
  if(r.email()!=null) { if(r.email().isBlank()) throw BusinessException.bad("INVALID_EMAIL","Email không được để trống"); u.email=r.email().trim().toLowerCase(Locale.ROOT); }
  if(r.code()!=null&&r.code().isBlank()&&u.role!=Role.ADMIN) throw BusinessException.bad("CODE_REQUIRED","Mã tài khoản không được để trống");
  if(r.departmentId()!=null&&!departments.existsById(r.departmentId())) throw BusinessException.missing();
  if(u.role==Role.STUDENT) { var s=students.findById(id).orElseThrow(); s.className=r.className(); s.departmentId=r.departmentId(); if(r.code()!=null) s.studentCode=r.code().trim(); }
  if(u.role==Role.LECTURER) { var l=lecturers.findById(id).orElseThrow(); l.departmentId=r.departmentId(); if(r.code()!=null) l.lecturerCode=r.code().trim(); }
  audit.log(actor,"ACCOUNT_UPDATED","USER",id,"Cập nhật hồ sơ tài khoản"); return views.user(u);
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void status(Long actor,Long id,UserStatus next) {
  if(actor.equals(id)&&next==UserStatus.LOCKED) throw BusinessException.bad("SELF_LOCK","Bạn không thể tự khóa tài khoản của mình");
  // Lock slots before appointment rows; serializes admin cancellation with bookings and lecturer actions.
  slots.lockAll(id);
  var u=users.lock(id).orElseThrow(BusinessException::missing); if(u.status==next) return;
  u.status=next; u.updatedAt=time.now();
  if(next==UserStatus.LOCKED&&u.role==Role.LECTURER) { appointments.cancelForLockedLecturer(actor,id); topics.cancelForLockedLecturer(actor,id); }
  audit.log(actor,next==UserStatus.LOCKED?"ACCOUNT_LOCKED":"ACCOUNT_UNLOCKED","USER",id,"Cập nhật trạng thái tài khoản");
 }
 @Transactional public void unblock(Long actor,Long id,boolean resetCount) {
  var s=students.lock(id).orElseThrow(BusinessException::missing); s.bookingBlockedUntil=null; if(resetCount) s.noShowCount=0;
  notifications.send(id,null,"UNBLOCKED","Đã mở khóa đặt lịch","Quản trị viên đã mở khóa đặt lịch"+(resetCount?" và đặt lại bộ đếm vắng mặt":"")); audit.log(actor,"BOOKING_UNBLOCKED","USER",id,"Mở khóa đặt lịch");
 }
 @Transactional public void resetNoShow(Long actor,Long id) {
  var s=students.lock(id).orElseThrow(BusinessException::missing); s.noShowCount=0;
  notifications.send(id,null,"UNBLOCKED","Đã đặt lại bộ đếm vắng mặt","Quản trị viên đã đặt lại bộ đếm vắng mặt. Thời hạn khóa đặt lịch hiện tại được giữ nguyên");
  audit.log(actor,"NO_SHOW_RESET","USER",id,"Đặt lại số lần vắng mặt");
 }
 @Transactional(readOnly=true) public PageResult<UserView> list(String q,Role role,Pageable page) { return views.users(users.search(q,role,page)); }
 @Transactional public void importLog(Long actor,int created,int errors) { audit.log(actor,"EXCEL_IMPORTED","USER",null,"Đã tạo "+created+" tài khoản; "+errors+" dòng lỗi"); }
}
