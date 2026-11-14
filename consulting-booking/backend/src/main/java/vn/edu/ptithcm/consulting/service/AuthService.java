package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.security.JwtService;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.util.Time;
import org.springframework.http.HttpStatus;
@Service @RequiredArgsConstructor
public class AuthService {
 private final UserRepository users; private final StudentRepository students; private final DepartmentRepository departments;
 private final PasswordEncoder passwords; private final JwtService jwt; private final ViewService views;
 private final AuditService audit; private final NotificationService notifications; private final Time time;
 @Value("${app.frontend-origin}") private String frontend;
 private String dummyPasswordHash;
 @jakarta.annotation.PostConstruct void prepareDummyPassword() { dummyPasswordHash=passwords.encode(UUID.randomUUID().toString()); }
 @Transactional public UserView register(Register r) {
  if(!r.password().equals(r.confirmPassword())) throw BusinessException.bad("PASSWORD_MISMATCH","Mật khẩu xác nhận chưa khớp");
  String email=r.email().trim().toLowerCase(Locale.ROOT);
  if(users.existsByEmail(email)||users.existsByPhone(r.phone())||students.existsByStudentCode(r.studentCode().trim())) throw BusinessException.conflict("DUPLICATE_ACCOUNT","Email, mã sinh viên hoặc số điện thoại đã được sử dụng");
  if(r.departmentId()!=null&&!departments.existsById(r.departmentId())) throw BusinessException.missing();
  var u=new User(); u.email=email; u.fullName=r.fullName().trim(); u.phone=r.phone(); u.passwordHash=passwords.encode(r.password()); u.role=Role.STUDENT; u.createdAt=time.now(); users.saveAndFlush(u);
  var s=new Student(); s.id=u.id; s.studentCode=r.studentCode().trim(); s.className=r.className(); s.departmentId=r.departmentId(); students.saveAndFlush(s);
  return views.user(u);
 }
 @Transactional(noRollbackFor=BusinessException.class) public Session login(Login r,String ip) {
  var u=users.lockEmail(r.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
  if(u!=null&&u.status==UserStatus.LOCKED) { audit.log(u.id,"LOGIN_FAILED","USER",u.id,"Tài khoản bị khóa",ip); throw BusinessException.forbidden("ACCOUNT_LOCKED","Tài khoản đã bị khóa"); }
  boolean correct=passwords.matches(r.password(),u==null?dummyPasswordHash:u.passwordHash);
  if(u!=null&&u.lockedUntil!=null&&u.lockedUntil.isAfter(time.now())) { audit.log(u.id,"LOGIN_FAILED","USER",u.id,"Đang tạm khóa đăng nhập",ip); throw credentials(); }
  if(u!=null&&u.lockedUntil!=null&&!u.lockedUntil.isAfter(time.now())) { u.failedLoginCount=0; u.lockedUntil=null; }
  if(u==null||!correct) {
   if(u!=null) { u.failedLoginCount++; if(u.failedLoginCount>=5) u.lockedUntil=time.now().plusMinutes(15); }
   audit.log(u==null?null:u.id,"LOGIN_FAILED","USER",u==null?null:u.id,"Thông tin đăng nhập không hợp lệ",ip); throw credentials();
  }
  u.failedLoginCount=0; u.lockedUntil=null; audit.log(u.id,"LOGIN_SUCCESS","USER",u.id,"Đăng nhập thành công",ip);
  return new Session(jwt.issue(u),views.user(u));
 }
 private BusinessException credentials() { return new BusinessException("INVALID_CREDENTIALS","Email hoặc mật khẩu không đúng; vui lòng thử lại sau nếu đã nhập sai nhiều lần",HttpStatus.UNAUTHORIZED); }
 @Transactional public void change(Long id,ChangePassword r) {
  var u=users.lock(id).orElseThrow(BusinessException::missing);
  if(!passwords.matches(r.oldPassword(),u.passwordHash)) throw BusinessException.bad("WRONG_PASSWORD","Mật khẩu hiện tại không đúng");
  u.passwordHash=passwords.encode(r.newPassword()); u.mustChangePassword=false; u.resetTokenHash=null; u.resetTokenExpiresAt=null; u.updatedAt=time.now();
 }
 public static String tokenHash(String token) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); } catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); } }
 @Transactional public void forgot(String email) {
  var u=users.lockEmail(email.trim().toLowerCase(Locale.ROOT)).orElse(null); if(u==null) return;
  byte[] bytes=new byte[32]; new SecureRandom().nextBytes(bytes); String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  u.resetTokenHash=tokenHash(token); u.resetTokenExpiresAt=time.now().plusMinutes(30);
  notifications.email(u.email,"Khôi phục mật khẩu PTIT", "Mở liên kết trong 30 phút để đặt lại mật khẩu: "+frontend+"/reset-password#token="+token);
 }
 @Transactional public void reset(Reset r) {
  var found=users.findByResetTokenHash(tokenHash(r.token())).orElseThrow(()->BusinessException.bad("INVALID_RESET_TOKEN","Liên kết không hợp lệ hoặc đã hết hạn"));
  var u=users.lock(found.id).orElseThrow();
  if(!tokenHash(r.token()).equals(u.resetTokenHash)||u.resetTokenExpiresAt==null||!u.resetTokenExpiresAt.isAfter(time.now())) throw BusinessException.bad("INVALID_RESET_TOKEN","Liên kết không hợp lệ hoặc đã hết hạn");
  u.passwordHash=passwords.encode(r.newPassword()); u.resetTokenHash=null; u.resetTokenExpiresAt=null; u.failedLoginCount=0; u.lockedUntil=null; u.updatedAt=time.now();
 }
}
