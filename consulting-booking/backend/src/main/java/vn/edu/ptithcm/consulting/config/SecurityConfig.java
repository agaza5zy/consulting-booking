package vn.edu.ptithcm.consulting.config;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.cors.*;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import vn.edu.ptithcm.consulting.security.JwtFilter;
import vn.edu.ptithcm.consulting.exception.ErrorResponse;
import vn.edu.ptithcm.consulting.util.Time;
@Configuration @EnableMethodSecurity @RequiredArgsConstructor
public class SecurityConfig {
 private final JwtFilter filter; private final ObjectMapper json; private final Time time;
 @Value("${app.frontend-origin}") private String origin;
 @Bean FilterRegistrationBean<JwtFilter> filterRegistration() { var b=new FilterRegistrationBean<>(filter); b.setEnabled(false); return b; }
 @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
  return http.csrf(c->c.disable()).cors(c->{}).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/auth/register","/api/auth/login","/api/auth/forgot-password","/api/auth/reset-password").permitAll().anyRequest().authenticated())
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->{ res.setStatus(401); res.setContentType("application/json;charset=UTF-8"); json.writeValue(res.getOutputStream(),new ErrorResponse(time.now(),401,"UNAUTHENTICATED","Vui lòng đăng nhập",List.of(),req.getRequestURI())); })
   .accessDeniedHandler((req,res,ex)->{ res.setStatus(403); res.setContentType("application/json;charset=UTF-8"); json.writeValue(res.getOutputStream(),new ErrorResponse(time.now(),403,"FORBIDDEN","Bạn không có quyền thực hiện thao tác này",List.of(),req.getRequestURI())); }))
   .addFilterBefore(filter,UsernamePasswordAuthenticationFilter.class).build();
 }
 @Bean CorsConfigurationSource corsConfigurationSource() { var c=new CorsConfiguration(); c.setAllowedOrigins(List.of(origin)); c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS")); c.setAllowedHeaders(List.of("Authorization","Content-Type")); c.setExposedHeaders(List.of("Content-Disposition")); var s=new UrlBasedCorsConfigurationSource(); s.registerCorsConfiguration("/**",c); return s; }
}
