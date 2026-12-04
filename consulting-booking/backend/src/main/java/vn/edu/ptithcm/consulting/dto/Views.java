package vn.edu.ptithcm.consulting.dto;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.domain.Page;
import java.time.*;
import java.util.*;
public final class Views {
 public record PageResult<T>(List<T> content,int page,int size,long totalElements,int totalPages) {
  public static <T> PageResult<T> of(Page<T> p) { return new PageResult<>(p.getContent(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages()); }
 }
 public record UserView(Long id,String email,String fullName,String phone,Role role,UserStatus status,String avatarUrl,boolean mustChangePassword,String code,String className,Integer departmentId,String academicTitle,String officeRoom,String bio,Set<Integer> fieldIds,int noShowCount,LocalDateTime bookingBlockedUntil) {}
 public record Session(String token,UserView user) {}
 public record SlotView(Long id,Long lecturerId,LocalDateTime startTime,LocalDateTime endTime,Mode mode,String location,String meetingLink,SlotStatus status,boolean past) {}
 public record AppointmentView(Long id,String code,Long studentId,String studentName,Long lecturerId,String lecturerName,SlotView slot,Integer fieldId,String topic,String description,Mode mode,AppointmentStatus status,String rejectReason,String cancelReason,Long cancelledBy,String resultNote,String followUpNote,boolean hasAttachment,LocalDateTime createdAt,boolean group,
  List<MemberView> members,LocalDateTime invitationDeadline) {}
 public record MemberView(Long studentId,String name,String code,AppointmentMember.Role role,AppointmentMember.Status status,LocalDateTime respondedAt) {}
 public record GroupCandidate(String code,String name) {}
 public record LecturerView(UserView profile,String departmentName,List<String> fields,Double averageRating) {}
 public record FeedbackView(Long id,Long appointmentId,int rating,String comment,LocalDateTime createdAt) {}
 public record TopicParticipant(Long studentId,String name,TopicRegistration.Status status,String question) {}
 public record TopicFeedbackView(Long id,int rating,String comment,LocalDateTime createdAt) {}
 public record TopicView(Long id,String code,Long lecturerId,String lecturerName,String departmentName,Long slotId,Integer fieldId,
  String topic,String description,String tags,Mode mode,String location,String meetingLink,LocalDateTime startTime,LocalDateTime endTime,
  LocalDateTime registrationDeadline,int minParticipants,int maxParticipants,long registered,TopicSession.Status status,
  TopicRegistration.Status registrationStatus,String cancelReason,String resultNote,String followUpNote,int cancelBeforeHours,int registerBeforeHours,
  List<TopicParticipant> participants,LocalDateTime createdAt) {}
 public record NotificationView(Long id,Long appointmentId,Long topicSessionId,String type,String title,String content,boolean read,LocalDateTime createdAt) {}
 public record DepartmentView(Integer id,String code,String name,String description) {}
 public record FieldView(Integer id,String name,String description,boolean active) {}
 public record ConfigView(String key,String value,String description) {}
 public record Skipped(LocalDateTime startTime,String reason) {}
 public record SlotReport(int created,List<Skipped> skipped) {}
 public record ImportError(int row,String reason) {}
 public record ImportReport(int created,List<ImportError> errors) {}
 private Views() {}
}
