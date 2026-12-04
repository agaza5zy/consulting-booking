package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface StudentRepository extends JpaRepository<Student,Long> {

 interface Candidate { String getCode(); String getName(); }
 List<Student> findByStudentCodeIn(Collection<String> codes);
 String CANDIDATES=" from Student s join User u on u.id=s.id where s.id<>:id and u.status=ACTIVE and (s.bookingBlockedUntil is null or s.bookingBlockedUntil<=:now) and (lower(s.studentCode) like :q or lower(u.fullName) like :q)";
 @Query(value="select s.studentCode as code,u.fullName as name"+CANDIDATES+" order by u.fullName,s.id",countQuery="select count(s)"+CANDIDATES)
 Page<Candidate> groupCandidates(Long id,String q,LocalDateTime now,Pageable page);
 boolean existsByStudentCode(String code);
 boolean existsByDepartmentId(Integer id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from Student s where s.id=:id") Optional<Student> lock(@Param("id") Long id);

}
