package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot,Long> {

 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from AvailabilitySlot s where s.id=:id") Optional<AvailabilitySlot> lock(@Param("id") Long id);
 boolean existsByLecturerIdAndStartTimeLessThanAndEndTimeGreaterThan(Long lecturerId,LocalDateTime end,LocalDateTime start);
 @Query("select s from AvailabilitySlot s join User u on u.id=s.lecturerId where s.lecturerId=:id and s.status=vn.edu.ptithcm.consulting.entity.SlotStatus.OPEN and u.status=vn.edu.ptithcm.consulting.entity.UserStatus.ACTIVE and s.startTime between :min and :max") Page<AvailabilitySlot> visible(@Param("id") Long id,@Param("min") LocalDateTime min,@Param("max") LocalDateTime max,Pageable page);
 long countByLecturerIdAndStatusAndStartTimeBetween(Long id,SlotStatus status,LocalDateTime from,LocalDateTime to);
 Optional<AvailabilitySlot> findByLecturerIdAndStartTime(Long id,LocalDateTime start);
 @Query("""
  select s.id from AvailabilitySlot s where s.id>:cursor and s.status in (OPEN,CLOSED)
  and s.endTime<:cutoff and not exists(select a.id from Appointment a where a.slotId=s.id)
  and not exists(select t.id from TopicSession t where t.slotId=s.id) order by s.id
  """)
 List<Long> cleanupCandidates(LocalDateTime cutoff,long cursor,Pageable limit);
 Page<AvailabilitySlot> findByLecturerIdAndEndTimeGreaterThanEqual(Long id,LocalDateTime now,Pageable page);
 Page<AvailabilitySlot> findByLecturerId(Long id,Pageable page);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from AvailabilitySlot s where s.lecturerId=:id order by s.id") List<AvailabilitySlot> lockAll(@Param("id") Long id);

}
