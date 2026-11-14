package vn.edu.ptithcm.consulting.util;
import java.time.*;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class Time {
 private final Clock clock;
 public LocalDateTime now() { return LocalDateTime.ofInstant(clock.instant(),ZoneId.of("Asia/Ho_Chi_Minh")); }
}
