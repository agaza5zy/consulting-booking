package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="departments")
public class Department {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Integer id;

@Column(length=20,nullable=false,unique=true) public String code;
@Column(length=100,nullable=false) public String name;
@Column(length=255) public String description;

}
