package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface LecturerRepository extends JpaRepository<Lecturer,Long> {
 @Query("select count(l) from Lecturer l where :id member of l.fieldIds") long countUsingField(@Param("id") Integer id);

 boolean existsByLecturerCode(String code);
 boolean existsByDepartmentId(Integer id);
 @Query("select l from Lecturer l join User u on u.id=l.id where u.status=vn.edu.ptithcm.consulting.entity.UserStatus.ACTIVE and (:q='' or lower(u.fullName) like lower(concat('%',:q,'%'))) and (:departmentId is null or l.departmentId=:departmentId) and (:fieldId is null or :fieldId member of l.fieldIds)") Page<Lecturer> search(@Param("q") String q,@Param("departmentId") Integer departmentId,@Param("fieldId") Integer fieldId,Pageable page);

}
