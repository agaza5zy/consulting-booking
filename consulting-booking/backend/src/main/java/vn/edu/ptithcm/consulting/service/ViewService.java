package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.util.Time;
import java.util.*;
import java.util.stream.Collectors;
@Service @RequiredArgsConstructor
public class ViewService {
 private final StudentRepository students; private final LecturerRepository lecturers; private final UserRepository users; private final AvailabilitySlotRepository slots; private final Time time;
 public UserView user(User u) {
  Student s=u.role==Role.STUDENT?students.findById(u.id).orElse(null):null;
  Lecturer l=u.role==Role.LECTURER?lecturers.findById(u.id).orElse(null):null;
  return user(u,s,l);
 }
 public UserView user(User u,Student s,Lecturer l) {
  return new UserView(u.id,u.email,u.fullName,u.phone,u.role,u.status,u.avatarUrl,u.mustChangePassword,s!=null?s.studentCode:l!=null?l.lecturerCode:null,s!=null?s.className:null,s!=null?s.departmentId:l!=null?l.departmentId:null,l!=null?l.academicTitle:null,l!=null?l.officeRoom:null,l!=null?l.bio:null,l!=null?Set.copyOf(l.fieldIds):Set.of(),s!=null?s.noShowCount:0,s!=null?s.bookingBlockedUntil:null);
 }
 public PageResult<UserView> users(Page<User> page) {
  var sm=students.findAllById(page.getContent().stream().filter(u->u.role==Role.STUDENT).map(u->u.id).toList()).stream().collect(Collectors.toMap(s->s.id,s->s));
  var lm=lecturers.findAllById(page.getContent().stream().filter(u->u.role==Role.LECTURER).map(u->u.id).toList()).stream().collect(Collectors.toMap(l->l.id,l->l));
  return PageResult.of(page.map(u->user(u,sm.get(u.id),lm.get(u.id))));
 }
 public SlotView slot(AvailabilitySlot s) { return new SlotView(s.id,s.lecturerId,s.startTime,s.endTime,s.mode,s.location,s.meetingLink,s.status,s.endTime.isBefore(time.now())); }
 public AppointmentView appointment(Appointment a) { return appointment(a,slots.findById(a.slotId).orElseThrow(),users.findById(a.studentId).orElseThrow(),users.findById(a.lecturerId).orElseThrow()); }
 public AppointmentView appointment(Appointment a,AvailabilitySlot s,User student,User lecturer) { return appointment(a,s,student,lecturer,List.of(),null,true); }
 public AppointmentView appointment(Appointment a,AvailabilitySlot s,User student,User lecturer,List<MemberView> members,java.time.LocalDateTime deadline,boolean mayReadResult) { return new AppointmentView(a.id,a.code,a.studentId,student.fullName,a.lecturerId,lecturer.fullName,slot(s),a.fieldId,a.topic,a.description,a.mode,a.status,a.rejectReason,a.cancelReason,a.cancelledBy,mayReadResult?a.resultNote:null,mayReadResult?a.followUpNote:null,mayReadResult&&a.attachmentUrl!=null,a.createdAt,a.group,members,deadline); }
 public PageResult<AppointmentView> appointments(Page<Appointment> page) {
  var slotMap=slots.findAllById(page.map(a->a.slotId).getContent()).stream().collect(Collectors.toMap(s->s.id,s->s));
  var ids=new HashSet<Long>(); page.forEach(a->{ids.add(a.studentId);ids.add(a.lecturerId);});
  var userMap=users.findAllById(ids).stream().collect(Collectors.toMap(u->u.id,u->u));
  return PageResult.of(page.map(a->appointment(a,slotMap.get(a.slotId),userMap.get(a.studentId),userMap.get(a.lecturerId))));
 }
}
