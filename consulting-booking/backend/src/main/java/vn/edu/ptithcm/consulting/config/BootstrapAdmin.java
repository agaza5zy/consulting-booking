package vn.edu.ptithcm.consulting.config;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.UserRepository;
import vn.edu.ptithcm.consulting.util.Time;
import vn.edu.ptithcm.consulting.dto.Requests;
@Component @RequiredArgsConstructor @org.springframework.core.annotation.Order(10)
public class BootstrapAdmin implements CommandLineRunner {
 private final UserRepository users; private final PasswordEncoder encoder; private final Time time;
 @Value("${app.bootstrap-email}") private String email; @Value("${app.bootstrap-password}") private String password;
 @Override @Transactional public void run(String... args) {
  if(email.isBlank()||users.existsByEmail(email.toLowerCase(java.util.Locale.ROOT))) return;
  if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||!password.matches(Requests.PASSWORD)) throw new IllegalArgumentException("Cấu hình tài khoản ADMIN khởi tạo chưa hợp lệ");
  var u=new User(); u.email=email.toLowerCase(java.util.Locale.ROOT); u.fullName="Quản trị viên PTIT"; u.role=Role.ADMIN; u.passwordHash=encoder.encode(password); u.mustChangePassword=true; u.createdAt=time.now(); users.save(u);
 }
}
