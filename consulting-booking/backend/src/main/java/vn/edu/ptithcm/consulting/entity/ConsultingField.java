package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="consulting_fields")
public class ConsultingField {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Integer id;

@Column(length=100,nullable=false,unique=true) public String name;
@Column(length=255) public String description;
@Column(name="is_active") public boolean active=true;

}
