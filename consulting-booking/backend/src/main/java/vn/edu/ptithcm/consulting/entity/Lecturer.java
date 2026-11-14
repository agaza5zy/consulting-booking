package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="lecturers")
public class Lecturer {
@Id @Column(name="user_id") public Long id;

@Column(length=20,nullable=false,unique=true) public String lecturerCode;
public Integer departmentId;
@Column(length=50) public String academicTitle;
@Column(length=50) public String officeRoom;
@Column(length=500) public String bio;
@ElementCollection @CollectionTable(name="lecturer_fields",joinColumns=@JoinColumn(name="lecturer_id")) @Column(name="field_id") public Set<Integer> fieldIds=new HashSet<>();

}
