package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface AppointmentRepository extends JpaRepository<Appointment,Long> {
 interface Joined { Appointment getAppointment(); AvailabilitySlot getSlot(); User getStudent(); User getLecturer(); }
 @Query(value="select a as appointment,s as slot,su as student,lu as lecturer from Appointment a join AvailabilitySlot s on s.id=a.slotId join User su on su.id=a.studentId join User lu on lu.id=a.lecturerId where (:student is null or a.studentId=:student) and (:lecturer is null or a.lecturerId=:lecturer) and (:status is null or a.status=:status)",countQuery="select count(a) from Appointment a where (:student is null or a.studentId=:student) and (:lecturer is null or a.lecturerId=:lecturer) and (:status is null or a.status=:status)") Page<Joined> searchJoined(@Param("student") Long student,@Param("lecturer") Long lecturer,@Param("status") AppointmentStatus status,Pageable page);

 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select a from Appointment a where a.id=:id") Optional<Appointment> lock(@Param("id") Long id);
 @Query("select a.slotId from Appointment a where a.id=:id") Optional<Long> slotId(@Param("id") Long id);
 @Query("select count(a) from Appointment a where a.status in (PENDING,CONFIRMED) and (a.studentId=:id or exists (select 1 from AppointmentMember m where m.appointmentId=a.id and m.studentId=:id and m.status=ACCEPTED))") long activeCount(@Param("id") Long id);
 @Query("select count(a) from Appointment a join AvailabilitySlot s on s.id=a.slotId where a.status in (PENDING,CONFIRMED) and (a.studentId=:id or exists (select 1 from AppointmentMember m where m.appointmentId=a.id and m.studentId=:id and m.status=ACCEPTED)) and s.startTime<:end and s.endTime>:start") long conflicts(@Param("id") Long id,@Param("start") LocalDateTime start,@Param("end") LocalDateTime end);
 String GROUPS_FILTER=" where (:lecturer is null or a.lecturerId=:lecturer) and (:status is null or a.status=:status) and (:groupOnly is null or a.group=:groupOnly) and (:student is null or (:invited=false and (a.studentId=:student or exists (select 1 from AppointmentMember m where m.appointmentId=a.id and m.studentId=:student and m.status=ACCEPTED))) or (:invited=true and a.status in (PENDING,CONFIRMED) and exists (select 1 from AppointmentMember m where m.appointmentId=a.id and m.studentId=:student and m.status=INVITED)))";
 @Query(value="select a as appointment,s as slot,su as student,lu as lecturer from Appointment a join AvailabilitySlot s on s.id=a.slotId join User su on su.id=a.studentId join User lu on lu.id=a.lecturerId"+GROUPS_FILTER,countQuery="select count(a) from Appointment a"+GROUPS_FILTER)
 Page<Joined> searchWithGroups(Long student,Long lecturer,AppointmentStatus status,Boolean groupOnly,boolean invited,Pageable page);
 Optional<Appointment> findByCode(String code);
 boolean existsBySlotId(Long id);
 boolean existsByFieldId(Integer id);
 List<Appointment> findByLecturerIdAndStatusIn(Long id,Collection<AppointmentStatus> states);
 @Query("select a.id from Appointment a where a.status in (vn.edu.ptithcm.consulting.entity.AppointmentStatus.PENDING,vn.edu.ptithcm.consulting.entity.AppointmentStatus.CONFIRMED) order by a.slotId,a.id") List<Long> scheduledIds();
 @Query("select a from Appointment a where (:student is null or a.studentId=:student) and (:lecturer is null or a.lecturerId=:lecturer) and (:status is null or a.status=:status)") Page<Appointment> search(@Param("student") Long student,@Param("lecturer") Long lecturer,@Param("status") AppointmentStatus status,Pageable page);

}
