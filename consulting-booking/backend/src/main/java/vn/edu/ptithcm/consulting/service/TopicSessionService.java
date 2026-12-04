package vn.edu.ptithcm.consulting.service;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.util.Time;
import static vn.edu.ptithcm.consulting.entity.TopicSession.Status.*;
import static vn.edu.ptithcm.consulting.entity.TopicRegistration.Status.REGISTERED;

@Service @RequiredArgsConstructor
public class TopicSessionService {
 private final TopicSessionRepository topics;
 private final TopicRegistrationRepository registrations;
 private final TopicFeedbackRepository feedback;
 private final AvailabilitySlotRepository slots;
 private final UserRepository users;
 private final StudentRepository students;
 private final ConsultingFieldRepository fields;
 private final AppointmentRepository appointments;
 private final ConfigService configs;
 private final NotificationService notifications;
 private final AuditService audit;
 private final Time time;

 private record Locked(TopicSession topic,AvailabilitySlot slot) {}
 private Locked lock(Long id) {
  Long slotId=topics.slotId(id).orElseThrow(BusinessException::missing);
  var slot=slots.lock(slotId).orElseThrow(BusinessException::missing);
  return new Locked(topics.lock(id).orElseThrow(BusinessException::missing),slot);
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public TopicView create(Long lecturer,TopicCreate input) {
  var slot=slots.lock(input.slotId()).orElseThrow(BusinessException::missing);
  owner(lecturer,slot.lecturerId);
  var user=users.lock(lecturer).orElseThrow(BusinessException::missing);
  if(user.status!=UserStatus.ACTIVE||slot.status!=SlotStatus.OPEN||topics.existsBySlotId(slot.id))
   throw BusinessException.conflict("SLOT_NOT_AVAILABLE","Khung giờ không còn trống cho buổi theo chủ đề");
  var policy=configs.policy();
  var now=time.now();
  var deadline=slot.startTime.minusHours(policy.topicRegisterBeforeHours());
  if(slot.startTime.isBefore(now.plusHours(policy.minBookHours()))||slot.startTime.isAfter(now.plusDays(policy.maxBookDays()))||deadline.isBefore(now))
   throw BusinessException.bad("INVALID_LEAD_TIME","Khung giờ nằm ngoài cửa sổ mở đăng ký");
  if(input.minParticipants()<1||input.maxParticipants()<input.minParticipants()||input.maxParticipants()>policy.topicMaxParticipants())
   throw BusinessException.bad("INVALID_CAPACITY","Sĩ số phải từ 1 đến "+policy.topicMaxParticipants()+", tối thiểu không vượt tối đa");
  if(input.mode()==Mode.BOTH||(slot.mode!=Mode.BOTH&&slot.mode!=input.mode()))
   throw BusinessException.bad("INVALID_MODE","Hình thức tư vấn không phù hợp với khung giờ");
  if(input.fieldId()!=null&&!fields.findById(input.fieldId()).map(f->f.active).orElse(false))
   throw BusinessException.bad("FIELD_INACTIVE","Lĩnh vực không tồn tại hoặc đã bị ẩn");
  var topic=new TopicSession();
  topic.lecturerId=lecturer; topic.slotId=slot.id; topic.fieldId=input.fieldId();
  topic.topic=input.topic().trim(); topic.tags=input.tags(); topic.description=input.description(); topic.mode=input.mode();
  if(topic.mode==Mode.OFFLINE) {
   topic.location=input.location()==null?slot.location:input.location();
   if(topic.location==null||topic.location.isBlank()) throw BusinessException.bad("LOCATION_REQUIRED","Vui lòng nhập địa điểm");
  } else {
   topic.meetingLink=input.meetingLink()==null?slot.meetingLink:input.meetingLink();
   if(!validLink(topic.meetingLink)) throw BusinessException.bad("INVALID_LINK","Vui lòng nhập đường dẫn họp HTTP hoặc HTTPS");
  }
  topic.minParticipants=input.minParticipants(); topic.maxParticipants=input.maxParticipants();
  topic.registrationDeadline=deadline; topic.status=OPEN; topic.createdAt=now; topic.updatedAt=now;
  topic.code=configs.nextCode(now.getYear(),"TD"); topic.policySnapshot=configs.snapshot(policy);
  slot.status=SlotStatus.BOOKED;
  topics.save(topic);
  log(topic,lecturer,"TOPIC_CREATED","Mở buổi theo chủ đề");
  return detail(null,topic.id,true);
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public TopicView register(Long student,Long id,TopicQuestion input) {
  var locked=lock(id);
  var topic=locked.topic();
  if(topic.status==FULL) throw BusinessException.conflict("TOPIC_FULL","Buổi tư vấn đã đủ chỗ");
  if(topic.status!=OPEN||time.now().isAfter(topic.registrationDeadline))
   throw BusinessException.conflict("REGISTRATION_CLOSED","Đã đóng đăng ký buổi tư vấn");
  var st=students.lock(student).orElseThrow(BusinessException::missing);
  var now=time.now();
  if(st.bookingBlockedUntil!=null&&st.bookingBlockedUntil.isAfter(now))
   throw BusinessException.forbidden("BOOKING_BLOCKED","Bạn đang bị khóa đặt lịch");
  var registration=registrations.findByTopicSessionIdAndStudentId(id,student).orElseGet(TopicRegistration::new);
  if(registration.status==REGISTERED) throw BusinessException.conflict("ALREADY_REGISTERED","Bạn đã đăng ký buổi tư vấn này");
  var policy=configs.policy();
  if(appointments.activeCount(student)+registrations.activeCount(student)>=policy.maxActive())
   throw BusinessException.bad("MAX_ACTIVE_EXCEEDED","Bạn đã đạt giới hạn lịch đang hoạt động");
  var slot=locked.slot();
  if(appointments.conflicts(student,slot.startTime,slot.endTime)+registrations.conflicts(student,slot.startTime,slot.endTime)>0)
   throw BusinessException.conflict("TIME_CONFLICT","Bạn có lịch tư vấn trùng thời gian");
  long count=registrations.countByTopicSessionIdAndStatus(id,REGISTERED);
  if(count>=topic.maxParticipants) throw BusinessException.conflict("TOPIC_FULL","Buổi tư vấn đã đủ chỗ");
  if(registration.id==null) { registration.topicSessionId=id; registration.studentId=student; registration.createdAt=now; }
  registration.status=REGISTERED; registration.question=input.question(); registration.updatedAt=now;
  registrations.save(registration);
  if(count+1==topic.maxParticipants) topic.status=FULL;
  log(topic,student,"TOPIC_REGISTERED","Đăng ký buổi theo chủ đề");
  notify(topic,student,"TOPIC_REGISTERED","Đã xác nhận đăng ký");
  return detail(student,id,false);
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public TopicView unregister(Long student,Long id) {
  var locked=lock(id);
  var topic=locked.topic();
  requireCancelable(locked);
  var registration=registered(id,student);
  registration.status=TopicRegistration.Status.CANCELLED;
  registration.updatedAt=time.now();
  topic.status=OPEN;
  log(topic,student,"TOPIC_UNREGISTERED","Hủy đăng ký");
  notify(topic,topic.lecturerId,"TOPIC_UNREGISTERED","Một sinh viên đã hủy đăng ký");
  return detail(student,id,false);
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public TopicView cancel(Long lecturer,Long id,Cancel input) {
  var locked=lock(id);
  owner(lecturer,locked.topic().lecturerId);
  requireCancelable(locked);
  cancel(locked,lecturer,input.reason(),SlotStatus.OPEN);
  return detail(null,id,true);
 }

 @Transactional
 public void cancelForLockedLecturer(Long admin,Long lecturer) {
  for(Long id:topics.futureIds(lecturer,time.now())) {
   var locked=lock(id);
   if(isOpen(locked.topic())&&!locked.slot().startTime.isBefore(time.now()))
    cancel(locked,admin,"Tài khoản giảng viên đã bị khóa",SlotStatus.CLOSED);
  }
 }

 private void cancel(Locked locked,Long actor,String reason,SlotStatus next) {
  var topic=locked.topic();
  topic.status=CANCELLED; topic.cancelReason=reason; locked.slot().status=next;
  for(var registration:registrations.findByTopicSessionIdAndStatusOrderByStudentId(topic.id,REGISTERED)) {
   registration.status=TopicRegistration.Status.CANCELLED; registration.updatedAt=time.now();
   notify(topic,registration.studentId,"TOPIC_CANCELLED","Buổi tư vấn đã bị hủy: "+reason);
  }
  notify(topic,topic.lecturerId,"TOPIC_CANCELLED","Buổi tư vấn đã bị hủy: "+reason);
  log(topic,actor,"TOPIC_CANCELLED",reason);
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void advance(Long id) {
  var locked=lock(id);
  var topic=locked.topic();
  if(!isOpen(topic)) return;
  var now=time.now();
  if(now.isAfter(topic.registrationDeadline)&&registrations.countByTopicSessionIdAndStatus(id,REGISTERED)<topic.minParticipants) {
   cancel(locked,null,"Không đủ số người đăng ký tối thiểu",SlotStatus.OPEN);
   return;
  }
  var start=locked.slot().startTime;
  if(!start.isAfter(now)) {
   topic.status=IN_PROGRESS;
   log(topic,null,"TOPIC_IN_PROGRESS","Đến giờ bắt đầu tư vấn");
   return;
  }
  if(!topic.reminder1hSent&&!start.isAfter(now.plusHours(1))) {
   topic.reminder1hSent=true; topic.reminder24hSent=true;
   remind(topic,"Buổi tư vấn bắt đầu trong vòng 1 giờ");
  } else if(!topic.reminder24hSent&&!start.isAfter(now.plusHours(24))) {
   topic.reminder24hSent=true;
   remind(topic,"Buổi tư vấn bắt đầu trong vòng 24 giờ");
  }
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public TopicView result(Long lecturer,Long id,TopicResult input) {
  var locked=lock(id);
  var topic=locked.topic();
  owner(lecturer,topic.lecturerId);
  var now=time.now();
  if(!(isOpen(topic)||topic.status==IN_PROGRESS)||now.isBefore(locked.slot().startTime))
   throw BusinessException.conflict("INVALID_STATE","Chỉ ghi kết quả khi buổi tư vấn đã bắt đầu");
  var participants=registrations.findByTopicSessionIdAndStatusOrderByStudentId(id,REGISTERED);
  if(participants.size()<topic.minParticipants)
   throw BusinessException.conflict("INVALID_STATE","Buổi tư vấn không đủ số người đăng ký tối thiểu");
  var attendance=new HashMap<Long,TopicRegistration.Status>();
  for(var entry:input.attendance()) {
   if((entry.status()!=TopicRegistration.Status.ATTENDED&&entry.status()!=TopicRegistration.Status.NO_SHOW)
       ||attendance.putIfAbsent(entry.studentId(),entry.status())!=null)
    throw BusinessException.bad("INVALID_ATTENDANCE","Điểm danh phải có đúng một kết quả hợp lệ cho mỗi sinh viên");
  }
  if(attendance.size()!=participants.size()||participants.stream().anyMatch(registration->!attendance.containsKey(registration.studentId)))
   throw BusinessException.bad("INVALID_ATTENDANCE","Cần điểm danh đủ sinh viên đã đăng ký");
  var policy=configs.restore(topic.policySnapshot);
  for(var registration:participants) {
   registration.status=attendance.get(registration.studentId); registration.updatedAt=now;
   if(registration.status!=TopicRegistration.Status.NO_SHOW) continue;
   var student=students.lock(registration.studentId).orElseThrow(BusinessException::missing);
   student.noShowCount++;
   if(student.noShowCount>=policy.noShowLimit()) {
    student.noShowCount=0;
    var until=now.plusDays(policy.blockDays());
    if(student.bookingBlockedUntil==null||student.bookingBlockedUntil.isBefore(until)) student.bookingBlockedUntil=until;
    notify(topic,student.id,"BLOCKED","Bạn bị khóa đặt lịch do vắng mặt nhiều lần");
   }
  }
  topic.status=COMPLETED; topic.resultNote=input.resultNote(); topic.followUpNote=input.followUpNote();
  log(topic,lecturer,"TOPIC_COMPLETED","Ghi kết quả và điểm danh");
  return detail(null,id,true);
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public TopicFeedbackView review(Long student,Long id,Review input) {
  var locked=lock(id);
  var topic=locked.topic();
  var registration=registrations.findByTopicSessionIdAndStudentId(id,student).orElseThrow(
   ()->BusinessException.forbidden("NOT_OWNER","Bạn chưa đăng ký buổi tư vấn"));
  if(topic.status!=COMPLETED||registration.status!=TopicRegistration.Status.ATTENDED)
   throw BusinessException.forbidden("NOT_ATTENDED","Chỉ sinh viên đã tham dự mới được đánh giá");
  if(time.now().isAfter(locked.slot().endTime.plusDays(7)))
   throw BusinessException.bad("FEEDBACK_EXPIRED","Đã quá hạn 7 ngày để đánh giá");
  if(feedback.existsByRegistrationId(registration.id))
   throw BusinessException.conflict("ALREADY_REVIEWED","Bạn đã đánh giá buổi tư vấn này");
  var result=new TopicFeedback();
  result.registrationId=registration.id; result.rating=(byte)input.rating();
  result.comment=input.comment(); result.createdAt=time.now();
  feedback.save(result);
  log(topic,student,"TOPIC_FEEDBACK","Đánh giá buổi theo chủ đề");
  return new TopicFeedbackView(result.id,result.rating,result.comment,result.createdAt);
 }

 @Transactional(readOnly=true)
 public TopicView get(Long student,Long id) { return detail(student,id,false); }

 @Transactional(readOnly=true)
 public TopicView manage(Long lecturer,Long id) {
  var row=topics.detail(null,id).orElseThrow(BusinessException::missing);
  if(lecturer!=null) owner(lecturer,row.getTopic().lecturerId);
  return view(row,true);
 }

 @Transactional(readOnly=true)
 public PageResult<TopicView> list(Long student,Long lecturer,TopicFilter filter,boolean mine,boolean discover,Pageable page) {
  String q=filter.q()==null||filter.q().isBlank()?null:"%"+filter.q().trim().toLowerCase(Locale.ROOT)+"%";
  return PageResult.of(topics.search(student,lecturer,filter.departmentId(),filter.fieldId(),filter.mode(),
   filter.from(),filter.to(),q,mine,Boolean.TRUE.equals(filter.onlyAvailable()),discover,time.now(),page).map(row->view(row,false)));
 }

 private TopicView detail(Long student,Long id,boolean manage) {
  return view(topics.detail(student,id).orElseThrow(BusinessException::missing),manage);
 }

 private TopicView view(TopicSessionRepository.Joined row,boolean manage) {
  var t=row.getTopic();
  var s=row.getSlot();
  var own=row.getRegistrationStatus();
  boolean participant=own!=null&&own!=TopicRegistration.Status.CANCELLED;
  var people=manage?registrations.participants(t.id).stream().map(p->{
   var r=p.getRegistration();
   return new TopicParticipant(r.studentId,p.getName(),r.status,r.question);
  }).toList():List.<TopicParticipant>of();
  var policy=configs.restore(t.policySnapshot);
  return new TopicView(t.id,t.code,t.lecturerId,row.getLecturerName(),row.getDepartmentName(),t.slotId,t.fieldId,t.topic,
   t.description,t.tags,t.mode,t.location,manage||participant?t.meetingLink:null,s.startTime,s.endTime,t.registrationDeadline,
   t.minParticipants,t.maxParticipants,row.getRegistered(),t.status,own,t.cancelReason,manage||participant?t.resultNote:null,
   manage||participant?t.followUpNote:null,policy.topicCancelBeforeHours(),policy.topicRegisterBeforeHours(),people,t.createdAt);
 }

 private TopicRegistration registered(Long id,Long student) {
  return registrations.findByTopicSessionIdAndStudentId(id,student).filter(r->r.status==REGISTERED).orElseThrow(
   ()->BusinessException.forbidden("NOT_OWNER","Bạn chưa đăng ký buổi tư vấn"));
 }
 private void requireCancelable(Locked locked) {
  if(!isOpen(locked.topic())) throw BusinessException.conflict("INVALID_STATE","Buổi tư vấn không còn mở");
  int hours=configs.restore(locked.topic().policySnapshot).topicCancelBeforeHours();
  if(time.now().plusHours(hours).isAfter(locked.slot().startTime))
   throw BusinessException.bad("CANCEL_TOO_LATE","Cần hủy trước ít nhất "+hours+" giờ");
 }
 private boolean isOpen(TopicSession topic) { return topic.status==OPEN||topic.status==FULL; }
 private void owner(Long actor,Long lecturer) {
  if(!actor.equals(lecturer)) throw BusinessException.forbidden("NOT_OWNER","Buổi tư vấn không thuộc về bạn");
 }
 private boolean validLink(String link) {
  if(link==null) return false;
  try {
   var uri=URI.create(link);
   return uri.getHost()!=null&&("http".equalsIgnoreCase(uri.getScheme())||"https".equalsIgnoreCase(uri.getScheme()));
  } catch(IllegalArgumentException e) { return false; }
 }
 private void remind(TopicSession topic,String text) {
  notify(topic,topic.lecturerId,"TOPIC_REMINDER",text);
  for(var r:registrations.findByTopicSessionIdAndStatusOrderByStudentId(topic.id,REGISTERED))
   notify(topic,r.studentId,"TOPIC_REMINDER",text);
 }
 private void notify(TopicSession topic,Long user,String type,String text) {
  notifications.sendTopic(user,topic.id,type,"Buổi tư vấn • "+topic.code,text);
 }
 private void log(TopicSession topic,Long actor,String action,String text) {
  topic.updatedAt=time.now();
  audit.log(actor,action,"TOPIC_SESSION",topic.id,text);
 }
}
