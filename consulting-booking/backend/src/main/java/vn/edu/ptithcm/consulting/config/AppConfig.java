package vn.edu.ptithcm.consulting.config;
import java.time.*;
import java.util.concurrent.Executor;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.info.Info;
@Configuration
public class AppConfig {
 @Bean Clock clock() { return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")); }
 @Bean PasswordEncoder passwordEncoder() { return new vn.edu.ptithcm.consulting.security.BcryptPasswordEncoder(); }
 @Bean("mailExecutor") Executor mailExecutor() { var e=new ThreadPoolTaskExecutor(); e.setCorePoolSize(2); e.setMaxPoolSize(4); e.setQueueCapacity(2000); e.setThreadNamePrefix("mail-"); e.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy()); e.initialize(); return e; }
 @Bean OpenAPI openAPI() { return new OpenAPI().info(new Info().title("PTIT • Lịch tư vấn").version("1.0")).components(new Components().addSecuritySchemes("bearerAuth",new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))).addSecurityItem(new SecurityRequirement().addList("bearerAuth")); }
}
