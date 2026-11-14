package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface UserRepository extends JpaRepository<User,Long> {

 Optional<User> findByEmail(String email);
 Optional<User> findByResetTokenHash(String hash);
 boolean existsByEmail(String email);
 boolean existsByPhone(String phone);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from User u where u.id=:id") Optional<User> lock(@Param("id") Long id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from User u where u.email=:email") Optional<User> lockEmail(@Param("email") String email);
 @Query("select u from User u where (:q='' or lower(u.fullName) like lower(concat('%',:q,'%')) or lower(u.email) like lower(concat('%',:q,'%'))) and (:role is null or u.role=:role)") Page<User> search(@Param("q") String q,@Param("role") Role role,Pageable page);

}
