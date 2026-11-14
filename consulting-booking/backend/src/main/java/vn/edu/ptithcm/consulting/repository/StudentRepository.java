package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface StudentRepository extends JpaRepository<Student,Long> {

 boolean existsByStudentCode(String code);
 boolean existsByDepartmentId(Integer id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from Student s where s.id=:id") Optional<Student> lock(@Param("id") Long id);

}
