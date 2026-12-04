package vn.edu.ptithcm.consulting.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.util.Time;
import static vn.edu.ptithcm.consulting.entity.AppointmentMember.Status.*;

@Service @RequiredArgsConstructor
public class GroupMembershipService {
 private final AppointmentMemberRepository members;
 private final StudentRepository students;
 private final UserRepository users;
 private final AppointmentRepository appointments;
 private final TopicRegistrationRepository topics;
 private final NotificationService notifications;
 private final AuditService audit;
 private final ConfigService configs;
 private final Time time;

 public List<Long> resolve(Long leader,List<String> codes,int maxMembers) {
  if(codes==null||codes.isEmpty()) return List.of();
  if(codes.size()>=maxMembers) throw BusinessException.bad("GROUP_TOO_LARGE","Nhóm chỉ được có tối đa "+maxMembers+" thành viên");
  var normalized=new HashSet<String>();
  for(String code:codes) {
   if(code==null||code.isBlank()||!normalized.add(code.strip().toUpperCase(Locale.ROOT)))
    throw BusinessException.bad("INVALID_MEMBER_CODES","Mã sinh viên phải hợp lệ và không được trùng");
  }
  var members=students.findByStudentCodeIn(normalized);
  if(members.size()!=codes.size()||members.stream().anyMatch(s->s.id.equals(leader)))
   throw BusinessException.bad("INVALID_MEMBER_CODES","Không tìm thấy thành viên hoặc bạn đã chọn chính mình");
  return members.stream().map(student->student.id).sorted().toList();
 }

 public void eligible(Student student) {
  if(users.findById(student.id).orElseThrow(BusinessException::missing).status!=UserStatus.ACTIVE)
   throw BusinessException.bad("MEMBER_INACTIVE","Tài khoản sinh viên đang bị khóa");
  if(student.bookingBlockedUntil!=null&&student.bookingBlockedUntil.isAfter(time.now()))
   throw BusinessException.forbidden("BOOKING_BLOCKED","Sinh viên đang bị khóa đặt lịch");
 }

 public void create(Appointment appointment,List<Long> invited) {
  if(invited.isEmpty()) return;
  save(appointment.id,appointment.studentId,AppointmentMember.Role.LEADER,ACCEPTED);
  for(Long id:invited) {
   save(appointment.id,id,AppointmentMember.Role.MEMBER,INVITED);
   notify(appointment,id,"GROUP_INVITED","Bạn được mời tham gia lịch tư vấn nhóm");
   audit.log(appointment.studentId,"GROUP_INVITED","APPOINTMENT",appointment.id,"Mời sinh viên "+id);
  }
 }

 private void save(Long appointment,Long student,AppointmentMember.Role role,AppointmentMember.Status status) {
  var member=new AppointmentMember();
  member.appointmentId=appointment; member.studentId=student; member.role=role; member.status=status;
  member.createdAt=time.now();
  if(status==ACCEPTED) member.respondedAt=member.createdAt;
  members.save(member);
 }

 public void respond(Appointment a,AvailabilitySlot slot,Long student,String action) {
  var member=members.findByAppointmentIdAndStudentId(a.id,student).filter(m->m.role==AppointmentMember.Role.MEMBER)
   .orElseThrow(()->BusinessException.forbidden("NOT_OWNER","Bạn không có lời mời của lịch tư vấn này"));
  if(!AppointmentService.active(a.status)||time.now().plusHours(configs.restore(a.policySnapshot).cancelBeforeHours()).isAfter(slot.startTime))
   throw BusinessException.conflict("INVITE_CLOSED","Đã quá hạn phản hồi hoặc rút khỏi lịch nhóm");
  var next=switch(action) {
   case "ACCEPT" -> ACCEPTED;
   case "DECLINE" -> DECLINED;
   case "WITHDRAW" -> REMOVED;
   default -> throw BusinessException.bad("INVALID_RESPONSE","Phản hồi lời mời không hợp lệ");
  };
  if((next==REMOVED&&member.status!=ACCEPTED)||(next!=REMOVED&&member.status!=INVITED))
   throw BusinessException.conflict("INVALID_STATE","Lời mời không còn ở trạng thái phù hợp");
  if(next==ACCEPTED) {
   var st=students.lock(student).orElseThrow(BusinessException::missing);
   eligible(st);
   var policy=configs.policy();
   if(appointments.activeCount(student)+topics.activeCount(student)>=policy.maxActive())
    throw BusinessException.bad("MAX_ACTIVE_EXCEEDED","Bạn đã đạt giới hạn lịch đang hoạt động");
   if(appointments.conflicts(student,slot.startTime,slot.endTime)+topics.conflicts(student,slot.startTime,slot.endTime)>0)
    throw BusinessException.conflict("TIME_CONFLICT","Bạn có lịch tư vấn trùng thời gian");
  }
  member.status=next; member.respondedAt=time.now();
  var text=switch(next) {
   case ACCEPTED -> "Một thành viên đã chấp nhận lời mời tư vấn nhóm";
   case DECLINED -> "Một thành viên đã từ chối lời mời tư vấn nhóm";
   case REMOVED -> "Một thành viên đã rút khỏi lịch tư vấn nhóm";
   default -> throw new IllegalStateException();
  };
  notify(a,a.studentId,"GROUP_"+next,text);
  notify(a,a.lecturerId,"GROUP_"+next,text);
  notifyOthers(a,student,true,"GROUP_"+next,text);
  audit.log(student,"GROUP_"+next,"APPOINTMENT",a.id,text);
 }

 public boolean canView(Appointment a,Long student,boolean allowInvited) {
  return a.group&&members.findByAppointmentIdAndStudentId(a.id,student)
   .map(m->m.status==ACCEPTED||(allowInvited&&m.status==INVITED)).orElse(false);
 }

 public List<MemberView> details(Appointment appointment) {
  if(!appointment.group) return List.of();
  return members.details(appointment.id).stream().map(row->{
   var m=row.getMember();
   return new MemberView(m.studentId,row.getName(),row.getCode(),m.role,m.status,m.respondedAt);
  }).toList();
 }

 public void notifyOthers(Appointment a,Long actor,boolean includeInvited,String type,String text) {
  if(a.group) for(Long recipient:members.recipients(a.id,includeInvited))
   if(!recipient.equals(actor)) notify(a,recipient,type,text);
 }

 private void notify(Appointment a,Long id,String type,String text) {
  notifications.send(id,a.id,type,"Lịch nhóm • "+a.code,text);
 }

 @Transactional(readOnly=true)
 public PageResult<GroupCandidate> search(Long actor,String q,Pageable page) {
  return PageResult.of(students.groupCandidates(actor,"%"+q.strip().toLowerCase(Locale.ROOT)+"%",time.now(),page)
   .map(row->new GroupCandidate(row.getCode(),row.getName())));
 }
}
