package vn.edu.ptithcm.consulting.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="topic_registrations")
public class TopicRegistration {
 public enum Status { REGISTERED, CANCELLED, ATTENDED, NO_SHOW }
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long topicSessionId;
 public Long studentId;
 @Enumerated(EnumType.STRING) public Status status;
 @Column(length=500) public String question;
 public LocalDateTime createdAt;
 public LocalDateTime updatedAt;
}
