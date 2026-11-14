package vn.edu.ptithcm.consulting.security;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.UserRepository;
import vn.edu.ptithcm.consulting.exception.ErrorResponse;
import vn.edu.ptithcm.consulting.util.Time;
@Component @RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
 private final JwtService jwt; private final UserRepository users; private final ObjectMapper json; private final Time time;
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
  String header=req.getHeader("Authorization");
  if(header!=null && header.startsWith("Bearer ")) {
   Actor actor;
   try { actor=jwt.parse(header.substring(7)); } catch(IllegalArgumentException e) { reject(res,req,401,"INVALID_TOKEN",e.getMessage()); return; }
   User u=users.findById(actor.id()).orElse(null);
   if(u==null||u.role!=actor.role()) { reject(res,req,401,"INVALID_TOKEN","Phiên đăng nhập không hợp lệ"); return; }
   if(u.status==UserStatus.LOCKED) { reject(res,req,403,"ACCOUNT_LOCKED","Tài khoản đã bị khóa"); return; }
   String path=req.getRequestURI().substring(req.getContextPath().length());
   if(u.mustChangePassword && !path.equals("/api/auth/change-password")) { reject(res,req,403,"MUST_CHANGE_PASSWORD","Bạn phải đổi mật khẩu tạm trước khi tiếp tục"); return; }
   SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(actor,null,List.of(new SimpleGrantedAuthority("ROLE_"+actor.role()))));
  }
  chain.doFilter(req,res);
 }
 private void reject(HttpServletResponse res,HttpServletRequest req,int status,String code,String message) throws IOException {
  res.setStatus(status); res.setContentType("application/json;charset=UTF-8"); json.writeValue(res.getOutputStream(),new ErrorResponse(time.now(),status,code,message,List.of(),req.getRequestURI()));
 }
}
