package vn.edu.ptithcm.consulting.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="topic_sessions")
public class TopicSession {
 public enum Status { OPEN, FULL, CANCELLED, IN_PROGRESS, COMPLETED }
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String code;
 public Long lecturerId;
 public Long slotId;
 public Integer fieldId;
 public String topic;
 @Column(length=1000) public String description;
 public String tags;
 @Enumerated(EnumType.STRING) public Mode mode;
 public String location;
 public String meetingLink;
 public int minParticipants;
 public int maxParticipants;
 public LocalDateTime registrationDeadline;
 @Enumerated(EnumType.STRING) public Status status;
 public String cancelReason;
 @Column(length=1000) public String resultNote;
 @Column(length=1000) public String followUpNote;
 @Column(name="reminder_24h_sent") public boolean reminder24hSent;
 @Column(name="reminder_1h_sent") public boolean reminder1hSent;
 @Column(length=1000) public String policySnapshot;
 public LocalDateTime createdAt;
 public LocalDateTime updatedAt;
}
