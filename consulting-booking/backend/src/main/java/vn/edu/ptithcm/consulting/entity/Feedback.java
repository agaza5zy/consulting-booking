package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="feedbacks")
public class Feedback {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

@Column(unique=true,nullable=false) public Long appointmentId;
@Column(columnDefinition="tinyint") public int rating;
@Column(length=500) public String comment;
public LocalDateTime createdAt;

}
