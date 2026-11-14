package vn.edu.ptithcm.consulting;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
@SpringBootApplication(exclude=org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class) @EnableAsync
public class ConsultingApplication {
 public static void main(String[] args) { SpringApplication.run(ConsultingApplication.class,args); }
}
