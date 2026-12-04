package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="appointments")
public class Appointment {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

@Column(length=20,nullable=false,unique=true) public String code;
@Column(name="is_group") public boolean group;
public Long studentId;
public Long lecturerId;
public Long slotId;
public Integer fieldId;
@Column(length=200) public String topic;
@Column(length=1000) public String description;
@Column(length=255) public String attachmentUrl;
@Enumerated(EnumType.STRING) @Column(columnDefinition="enum('OFFLINE','ONLINE')") public Mode mode;
@Enumerated(EnumType.STRING) @Column(columnDefinition="enum('PENDING','CONFIRMED','REJECTED','EXPIRED','CANCELLED','IN_PROGRESS','COMPLETED','NO_SHOW')") public AppointmentStatus status=AppointmentStatus.PENDING;
@Column(length=255) public String rejectReason;
@Column(length=255) public String cancelReason;
public Long cancelledBy;
@Column(length=1000) public String resultNote;
@Column(length=500) public String followUpNote;
@Column(name="reminder_24h_sent") public boolean reminder24hSent;
@Column(name="reminder_1h_sent") public boolean reminder1hSent;
@Column(length=1000,nullable=false) public String policySnapshot;
public LocalDateTime createdAt;
public LocalDateTime updatedAt;

}
