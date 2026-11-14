package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="students")
public class Student {
@Id @Column(name="user_id") public Long id;

@Column(length=20,nullable=false,unique=true) public String studentCode;
@Column(length=30) public String className;
public Integer departmentId;
public int noShowCount;
public LocalDateTime bookingBlockedUntil;

}
