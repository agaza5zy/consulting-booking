package vn.edu.ptithcm.consulting.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.edu.ptithcm.consulting.entity.AppointmentMember;

public interface AppointmentMemberRepository extends JpaRepository<AppointmentMember,Long> {
 interface MemberRow { AppointmentMember getMember(); String getName(); String getCode(); }
 Optional<AppointmentMember> findByAppointmentIdAndStudentId(Long appointmentId,Long studentId);
 @Query("select m as member,u.fullName as name,s.studentCode as code from AppointmentMember m join User u on u.id=m.studentId join Student s on s.id=m.studentId where m.appointmentId=:id order by m.role,m.id")
 List<MemberRow> details(Long id);
 @Query("select m.studentId from AppointmentMember m where m.appointmentId=:id and m.role=MEMBER and (m.status=ACCEPTED or (:includeInvited=true and m.status=INVITED)) order by m.studentId")
 List<Long> recipients(Long id,boolean includeInvited);
}
