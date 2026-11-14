package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface FeedbackRepository extends JpaRepository<Feedback,Long> {
 interface Average { Long getLecturerId(); Double getRating(); }
 @Query("select a.lecturerId as lecturerId, round(avg(f.rating),1) as rating from Feedback f join Appointment a on a.id=f.appointmentId where a.lecturerId in :ids group by a.lecturerId") List<Average> averages(@Param("ids") Collection<Long> ids);

 boolean existsByAppointmentId(Long id);
 @Query("select round(avg(f.rating),1) from Feedback f join Appointment a on a.id=f.appointmentId where a.lecturerId=:id") Double average(@Param("id") Long id);
 @Query("select f from Feedback f join Appointment a on a.id=f.appointmentId where a.lecturerId=:id") Page<Feedback> byLecturer(@Param("id") Long id,Pageable page);

}
