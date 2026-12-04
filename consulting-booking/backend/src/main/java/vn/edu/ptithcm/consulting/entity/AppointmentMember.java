package vn.edu.ptithcm.consulting.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="appointment_members")
public class AppointmentMember {
 public enum Role { LEADER, MEMBER }
 public enum Status { INVITED, ACCEPTED, DECLINED, REMOVED }
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long appointmentId;
 public Long studentId;
 @Enumerated(EnumType.STRING) public Role role;
 @Enumerated(EnumType.STRING) public Status status;
 public LocalDateTime createdAt;
 public LocalDateTime respondedAt;
}
