package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="activity_logs")
public class ActivityLog {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

public Long userId;
@Column(length=50) public String action;
@Column(length=30) public String entityType;
@Column(length=30) public String entityId;
@Column(length=500) public String detail;
@Column(length=45) public String ipAddress;
public LocalDateTime createdAt;

}
