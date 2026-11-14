package vn.edu.ptithcm.consulting.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="users")
public class User {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

@Column(nullable=false,length=100,unique=true) public String email;
@Column(nullable=false,length=255) public String passwordHash;
@Column(nullable=false,length=100) public String fullName;
@Column(length=10,unique=true) public String phone;
@Enumerated(EnumType.STRING) @Column(nullable=false,columnDefinition="enum('STUDENT','LECTURER','ADMIN')") public Role role;
@Enumerated(EnumType.STRING) @Column(nullable=false,columnDefinition="enum('ACTIVE','LOCKED')") public UserStatus status=UserStatus.ACTIVE;
@Column(length=255) public String avatarUrl;
public int failedLoginCount;
public LocalDateTime lockedUntil;
public boolean mustChangePassword;
@Column(length=64) public String resetTokenHash;
public LocalDateTime resetTokenExpiresAt;
public LocalDateTime createdAt;
public LocalDateTime updatedAt;

}
