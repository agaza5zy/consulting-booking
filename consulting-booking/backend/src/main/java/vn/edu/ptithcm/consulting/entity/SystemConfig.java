package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="system_configs")
public class SystemConfig {
@Id @Column(length=50) public String configKey;

@Column(length=100,nullable=false) public String configValue;
@Column(length=255) public String description;

}
