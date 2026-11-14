package vn.edu.ptithcm.consulting.controller;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.*;
import java.io.IOException;
import vn.edu.ptithcm.consulting.security.Actor;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.service.*;
import vn.edu.ptithcm.consulting.util.Pages;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
 private final AuthService auth;
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public UserView register(@Valid @RequestBody Register r) { return auth.register(r); }
 @PostMapping("/login") public Session login(@Valid @RequestBody Login r,jakarta.servlet.http.HttpServletRequest req) { return auth.login(r,req.getRemoteAddr()); }
 @PostMapping("/change-password") public Map<String,String> change(@AuthenticationPrincipal Actor a,@Valid @RequestBody ChangePassword r) { auth.change(a.id(),r); return Map.of("message","Đổi mật khẩu thành công"); }
 @PostMapping("/forgot-password") public Map<String,String> forgot(@Valid @RequestBody Forgot r) { auth.forgot(r.email()); return Map.of("message","Nếu email tồn tại, liên kết khôi phục sẽ được gửi đến bạn"); }
 @PostMapping("/reset-password") public Map<String,String> reset(@Valid @RequestBody Reset r) { auth.reset(r); return Map.of("message","Đặt lại mật khẩu thành công"); }
}
