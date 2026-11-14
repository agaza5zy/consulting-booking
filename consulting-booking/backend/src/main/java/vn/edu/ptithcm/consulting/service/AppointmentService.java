package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.security.Actor;
import vn.edu.ptithcm.consulting.util.Time;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static vn.edu.ptithcm.consulting.entity.AppointmentStatus.*;
@Service @RequiredArgsConstructor
public class AppointmentService {
 private final AppointmentRepository appointments; private final AvailabilitySlotRepository slots; private final UserRepository users; private final StudentRepository students; private final ConsultingFieldRepository fields;
 private final FeedbackRepository feedback; private final ConfigService configs; private final NotificationService notifications; private final AuditService audit; private final ViewService views; private final Time time;
 public static boolean active(AppointmentStatus s) { return s==PENDING||s==CONFIRMED; }
 @Transactional public AppointmentView book(Long student,Book r) {
  // The slot is always the first locked row. Student lock also serializes bookings across different slots.
  var s=slots.lock(r.slotId()).orElseThrow(()->BusinessException.conflict("SLOT_NOT_AVAILABLE","Khung giờ không còn trống"));
  var lecturer=users.lock(s.lecturerId).orElseThrow();
  if(s.status!=SlotStatus.OPEN||lecturer.status!=UserStatus.ACTIVE) throw BusinessException.conflict("SLOT_NOT_AVAILABLE","Khung giờ không còn trống");
  var st=students.lock(student).orElseThrow(BusinessException::missing); var now=time.now();
  if(st.bookingBlockedUntil!=null&&st.bookingBlockedUntil.isAfter(now)) throw BusinessException.forbidden("BOOKING_BLOCKED","Bạn bị khóa đặt lịch đến "+st.bookingBlockedUntil.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
  var p=configs.policy();
  if(s.startTime.isBefore(now.plusHours(p.minBookHours()))||s.startTime.isAfter(now.plusDays(p.maxBookDays()))) throw BusinessException.bad("INVALID_LEAD_TIME","Cần đặt trước ít nhất "+p.minBookHours()+" giờ và tối đa "+p.maxBookDays()+" ngày");
  if(appointments.activeCount(student)>=p.maxActive()) throw BusinessException.bad("MAX_ACTIVE_EXCEEDED","Bạn chỉ được có tối đa "+p.maxActive()+" lịch đang chờ hoặc đã xác nhận");
  if(appointments.conflicts(student,s.startTime,s.endTime)>0) throw BusinessException.conflict("TIME_CONFLICT","Bạn đã có lịch hẹn đang hoạt động trùng thời gian");
  if(r.mode()==null||r.mode()==Mode.BOTH||(s.mode!=Mode.BOTH&&s.mode!=r.mode())) throw BusinessException.bad("INVALID_MODE","Hình thức tư vấn không phù hợp với khung giờ");
  if(r.topic()==null||r.topic().isBlank()||r.topic().length()>200||(r.description()!=null&&r.description().length()>1000)) throw new BusinessException("VALIDATION_ERROR","Chủ đề bắt buộc, tối đa 200 ký tự; mô tả tối đa 1.000 ký tự",HttpStatus.BAD_REQUEST);
  if(r.fieldId()!=null&&!fields.findById(r.fieldId()).map(f->f.active).orElse(false)) throw BusinessException.bad("FIELD_INACTIVE","Lĩnh vực không tồn tại hoặc đã bị ẩn");
  var a=new Appointment(); a.studentId=student; a.lecturerId=s.lecturerId; a.slotId=s.id; a.fieldId=r.fieldId(); a.topic=r.topic().trim(); a.description=r.description(); a.mode=r.mode(); a.code=configs.nextCode(now.getYear()); a.createdAt=now; a.policySnapshot=configs.snapshot(p);
  appointments.saveAndFlush(a); s.status=SlotStatus.HELD; changed(a,student,"Gửi yêu cầu tư vấn"); notify(a,a.lecturerId,"NEW_REQUEST","Yêu cầu tư vấn mới"); return views.appointment(a);
 }
 public Appointment locked(Long id) {
  Long sid=appointments.slotId(id).orElseThrow(BusinessException::missing); slots.lock(sid).orElseThrow(BusinessException::missing); return appointments.lock(id).orElseThrow(BusinessException::missing);
 }
 public void participant(Actor actor,Appointment a) { if(actor.role()!=Role.ADMIN&&!actor.id().equals(a.studentId)&&!actor.id().equals(a.lecturerId)) throw BusinessException.forbidden("NOT_OWNER","Lịch hẹn không thuộc về bạn"); }
 private void lecturer(Long id,Appointment a) { if(!id.equals(a.lecturerId)) throw BusinessException.forbidden("NOT_OWNER","Chỉ giảng viên của lịch hẹn được thực hiện thao tác này"); }
 @Transactional public AppointmentView decide(Long owner,Long id,Decision r) {
  var a=locked(id); lecturer(owner,a);
  if(a.status==EXPIRED||a.status==CANCELLED) throw BusinessException.conflict("REQUEST_NO_LONGER_VALID","Yêu cầu không còn hiệu lực");
  if(a.status!=PENDING) throw BusinessException.conflict("INVALID_STATE","Chỉ xử lý được yêu cầu đang chờ xác nhận");
  var s=slots.findById(a.slotId).orElseThrow();
  if(r.decision().equals("ACCEPT")) { a.status=CONFIRMED; s.status=SlotStatus.BOOKED; notify(a,a.studentId,"CONFIRMED","Lịch tư vấn đã được xác nhận"); }
  else { if(r.reason()==null||r.reason().isBlank()||r.reason().length()>255) throw BusinessException.bad("REASON_REQUIRED","Vui lòng nhập lý do từ chối, tối đa 255 ký tự"); a.status=REJECTED; a.rejectReason=r.reason(); s.status=SlotStatus.OPEN; notify(a,a.studentId,"REJECTED","Yêu cầu tư vấn bị từ chối: "+r.reason()); }
  changed(a,owner,"Phản hồi yêu cầu"); return views.appointment(a);
 }
 @Transactional public AppointmentView cancel(Actor actor,Long id,Cancel r) {
  var a=locked(id); if(actor.role()==Role.ADMIN) throw BusinessException.forbidden("FORBIDDEN","Quản trị viên chỉ hủy lịch khi khóa tài khoản giảng viên"); participant(actor,a);
  if(!active(a.status)) throw BusinessException.conflict("INVALID_STATE","Chỉ hủy được lịch đang chờ hoặc đã xác nhận");
  var s=slots.findById(a.slotId).orElseThrow(); var p=configs.restore(a.policySnapshot);
  if(time.now().plusHours(p.cancelBeforeHours()).isAfter(s.startTime)) throw BusinessException.bad("CANCEL_TOO_LATE","Cần hủy trước ít nhất "+p.cancelBeforeHours()+" giờ. Vui lòng liên hệ trực tiếp bên còn lại");
  a.status=CANCELLED; a.cancelReason=r.reason(); a.cancelledBy=actor.id(); s.status=SlotStatus.OPEN; changed(a,actor.id(),"Hủy lịch"); notify(a,actor.id().equals(a.studentId)?a.lecturerId:a.studentId,"CANCELLED","Lịch tư vấn đã bị hủy: "+r.reason()); return views.appointment(a);
 }
 @Transactional public void cancelForLockedLecturer(Long admin,Long lecturer) {
  // Caller has locked every slot of this lecturer, in ascending ID order.
  var pending=appointments.findByLecturerIdAndStatusIn(lecturer,List.of(PENDING,CONFIRMED));
  pending.sort(Comparator.comparing(a->a.slotId));
  for(var found:pending) { var a=locked(found.id); var s=slots.findById(a.slotId).orElseThrow();
   if(active(a.status)&&!s.startTime.isBefore(time.now())) { a.status=CANCELLED; a.cancelReason="Tài khoản giảng viên đã bị khóa"; a.cancelledBy=admin; s.status=SlotStatus.CLOSED; changed(a,admin,"Hủy do khóa giảng viên"); notify(a,a.studentId,"CANCELLED",a.cancelReason); }
  }
 }
 @Transactional public AppointmentView result(Long owner,Long id,Result r) {
  var a=locked(id); lecturer(owner,a); var s=slots.findById(a.slotId).orElseThrow();
  if((a.status!=IN_PROGRESS&&a.status!=CONFIRMED)||time.now().isBefore(s.startTime)) throw BusinessException.conflict("INVALID_STATE","Chỉ ghi nhận lịch đã đến giờ bắt đầu và đang được thực hiện");
  if(r.status()!=COMPLETED&&r.status()!=NO_SHOW) throw BusinessException.bad("INVALID_RESULT","Kết quả phải là hoàn thành hoặc vắng mặt");
  if(r.status()==COMPLETED&&(r.resultNote()==null||r.resultNote().isBlank())) throw BusinessException.bad("RESULT_REQUIRED","Vui lòng nhập kết quả buổi tư vấn");
  a.status=r.status(); a.resultNote=r.resultNote(); a.followUpNote=r.followUpNote(); s.status=SlotStatus.BOOKED;
  if(a.status==NO_SHOW) { var st=students.lock(a.studentId).orElseThrow(); var p=configs.restore(a.policySnapshot); st.noShowCount++;
   if(st.noShowCount>=p.noShowLimit()) { st.noShowCount=0; st.bookingBlockedUntil=time.now().plusDays(p.blockDays()); notify(a,st.id,"BLOCKED","Bạn bị khóa đặt lịch đến "+st.bookingBlockedUntil.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))+" do vắng mặt nhiều lần"); }
  }
  changed(a,owner,"Ghi nhận kết quả"); return views.appointment(a);
 }
 @Transactional public FeedbackView review(Long owner,Long id,Review r) {
  var a=locked(id); if(!owner.equals(a.studentId)) throw BusinessException.forbidden("NOT_OWNER","Chỉ sinh viên của lịch hẹn được đánh giá");
  if(a.status!=COMPLETED) throw BusinessException.bad("NOT_COMPLETED","Chỉ đánh giá được lịch đã hoàn thành");
  if(time.now().isAfter(slots.findById(a.slotId).orElseThrow().endTime.plusDays(7))) throw BusinessException.bad("FEEDBACK_EXPIRED","Đã quá hạn 7 ngày để đánh giá");
  if(feedback.existsByAppointmentId(id)) throw BusinessException.conflict("ALREADY_REVIEWED","Bạn đã đánh giá lịch hẹn này");
  var f=new Feedback(); f.appointmentId=id; f.rating=r.rating(); f.comment=r.comment(); f.createdAt=time.now(); feedback.saveAndFlush(f); return new FeedbackView(f.id,f.appointmentId,f.rating,f.comment,f.createdAt);
 }
 @Transactional(readOnly=true) public AppointmentView get(Actor actor,Long id) { var a=appointments.findById(id).orElseThrow(BusinessException::missing); participant(actor,a); return views.appointment(a); }
 @Transactional(readOnly=true) public PageResult<AppointmentView> list(Actor actor,AppointmentStatus status,Long lecturer,Long student,Pageable page) { return PageResult.of(appointments.searchJoined(actor.role()==Role.STUDENT?actor.id():student,actor.role()==Role.LECTURER?actor.id():lecturer,status,page).map(r->views.appointment(r.getAppointment(),r.getSlot(),r.getStudent(),r.getLecturer()))); }
 @Transactional public void expire(Long id) { var a=locked(id); if(a.status!=PENDING) return; var s=slots.findById(a.slotId).orElseThrow(); var now=time.now();
  if(a.createdAt.isBefore(now.minusHours(configs.restore(a.policySnapshot).respondHours()))||!s.startTime.isAfter(now)) { a.status=EXPIRED; s.status=SlotStatus.OPEN; changed(a,null,"Yêu cầu tự hết hạn"); notify(a,a.studentId,"EXPIRED","Yêu cầu tư vấn đã hết hạn"); notify(a,a.lecturerId,"EXPIRED","Yêu cầu tư vấn đã hết hạn"); }
 }
 @Transactional public void advanceAndRemind(Long id) {
  var a=locked(id); if(a.status!=CONFIRMED) return; var s=slots.findById(a.slotId).orElseThrow(); var now=time.now();
  if(!s.startTime.isAfter(now)) { a.status=IN_PROGRESS; changed(a,null,"Đến giờ bắt đầu tư vấn"); return; }
  if(!a.reminder1hSent&&!s.startTime.isAfter(now.plusHours(1))) { a.reminder1hSent=true; a.reminder24hSent=true; remind(a,"Buổi tư vấn bắt đầu trong vòng 1 giờ"); }
  else if(!a.reminder24hSent&&!s.startTime.isAfter(now.plusHours(24))) { a.reminder24hSent=true; remind(a,"Buổi tư vấn bắt đầu trong vòng 24 giờ"); }
 }
 private void remind(Appointment a,String text) { notify(a,a.studentId,"REMINDER",text); notify(a,a.lecturerId,"REMINDER",text); }
 private void notify(Appointment a,Long user,String type,String text) { notifications.send(user,a.id,type,"Lịch tư vấn • "+a.code,text); }
 private void changed(Appointment a,Long actor,String detail) { a.updatedAt=time.now(); audit.log(actor,"APPOINTMENT_"+a.status,"APPOINTMENT",a.id,detail); }
}
