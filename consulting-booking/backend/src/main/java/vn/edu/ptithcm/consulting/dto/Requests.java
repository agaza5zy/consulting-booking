package vn.edu.ptithcm.consulting.dto;
import jakarta.validation.constraints.*;
import vn.edu.ptithcm.consulting.entity.*;
import java.time.*;
import java.util.*;
public final class Requests {
 public static final String PASSWORD="(?s)^(?=.*\\p{Lu})(?=.*\\p{Ll})(?=.*[0-9]).{8,}$";
 public record Register(@NotBlank @Email @Size(max=100) String email,@NotBlank @Size(max=100) String fullName,@NotBlank @Size(max=20) String studentCode,@NotNull @Pattern(regexp="[0-9]{10}") String phone,@NotNull @Pattern(regexp=PASSWORD,message="Mật khẩu tối thiểu 8 ký tự, gồm chữ hoa, chữ thường và số") String password,@NotBlank String confirmPassword,@Size(max=30) String className,Integer departmentId) {}
 public record Login(@NotBlank @Email String email,@NotBlank String password) {}
 public record ChangePassword(@NotBlank String oldPassword,@NotNull @Pattern(regexp=PASSWORD) String newPassword) {}
 public record Forgot(@NotBlank @Email String email) {}
 public record Reset(@NotBlank String token,@NotNull @Pattern(regexp=PASSWORD) String newPassword) {}
 public record Profile(@Size(max=100) String fullName,@Pattern(regexp="[0-9]{10}") String phone,@Size(max=30) String className,@Size(max=255) String avatarUrl,@Size(max=50) String academicTitle,@Size(max=50) String officeRoom,@Size(max=500) String bio,Set<Integer> fieldIds) {}
 public record Slots(@NotNull LocalDateTime startTime,@NotNull LocalDateTime endTime,@NotNull Mode mode,@Size(max=100) String location,@Size(max=255) String meetingLink,LocalDate repeatUntil) {}
 public record Book(@NotNull Long slotId,Integer fieldId,String topic,String description,Mode mode) {}
 public record Decision(@NotBlank @Pattern(regexp="ACCEPT|REJECT") String decision,@Size(max=255) String reason) {}
 public record Cancel(@NotBlank @Size(max=255) String reason) {}
 public record Result(@NotNull AppointmentStatus status,@Size(max=1000) String resultNote,@Size(max=500) String followUpNote) {}
 public record Review(@Min(1) @Max(5) int rating,@Size(max=500) String comment) {}
 public record Account(@NotBlank @Email @Size(max=100) String email,@NotBlank @Size(max=100) String fullName,@Pattern(regexp="[0-9]{10}") String phone,@NotNull Role role,@Size(max=20) String code,@Size(max=30) String className,Integer departmentId) {}
 public record AccountEdit(@NotBlank @Size(max=100) String fullName,@Pattern(regexp="[0-9]{10}") String phone,@Size(max=30) String className,Integer departmentId,@Email @Size(max=100) String email,@Size(max=20) String code) {}
 public record Status(@NotNull UserStatus status) {}
 public record DepartmentInput(@NotBlank @Size(max=20) String code,@NotBlank @Size(max=100) String name,@Size(max=255) String description) {}
 public record FieldInput(@NotBlank @Size(max=100) String name,@Size(max=255) String description,boolean active) {}
 public record ConfigInput(@NotBlank String value) {}
 public record SlotState(@NotNull SlotStatus status) {}
 public record Unblock(boolean resetCount) {}
 private Requests() {}
}
