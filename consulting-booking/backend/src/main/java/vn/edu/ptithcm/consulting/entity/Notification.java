package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="notifications")
public class Notification {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

public Long userId;
public Long appointmentId;
public Long topicSessionId;
@Column(length=30) public String type;
@Column(length=150) public String title;
@Column(length=500) public String content;
@Column(name="is_read") public boolean read;
public LocalDateTime createdAt;

}
