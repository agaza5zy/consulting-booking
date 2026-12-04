package vn.edu.ptithcm.consulting.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="topic_feedbacks")
public class TopicFeedback {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long registrationId;
 public byte rating;
 @Column(length=500) public String comment;
 public LocalDateTime createdAt;
}
