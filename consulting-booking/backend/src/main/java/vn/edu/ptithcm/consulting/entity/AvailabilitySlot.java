package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="availability_slots")
public class AvailabilitySlot {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

public Long lecturerId;
public LocalDateTime startTime;
public LocalDateTime endTime;
@Enumerated(EnumType.STRING) @Column(columnDefinition="enum('OFFLINE','ONLINE','BOTH')") public Mode mode;
@Column(length=100) public String location;
@Column(length=255) public String meetingLink;
@Enumerated(EnumType.STRING) @Column(columnDefinition="enum('OPEN','HELD','BOOKED','CLOSED')") public SlotStatus status=SlotStatus.OPEN;
public LocalDateTime createdAt;

}
