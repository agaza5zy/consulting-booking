package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import vn.edu.ptithcm.consulting.dto.Requests.Slots;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.util.Time;
import java.time.*;
import java.util.*;
@Service @RequiredArgsConstructor
public class SlotService {
 private final TopicSessionRepository topics;
 private final AvailabilitySlotRepository slots; private final UserRepository users; private final AppointmentRepository appointments; private final ConfigService configs; private final ViewService views; private final Time time;
 @Transactional public SlotReport create(Long owner,Slots r) {
  users.lock(owner).orElseThrow(BusinessException::missing);
  if(!r.endTime().isAfter(r.startTime())) throw BusinessException.bad("INVALID_SLOT_RANGE","Giờ kết thúc phải sau giờ bắt đầu");
  if((r.mode()==Mode.OFFLINE||r.mode()==Mode.BOTH)&&(r.location()==null||r.location().isBlank())) throw BusinessException.bad("LOCATION_REQUIRED","Vui lòng nhập địa điểm tư vấn");
  if((r.mode()==Mode.ONLINE||r.mode()==Mode.BOTH)&&(r.meetingLink()==null||!r.meetingLink().matches("https?://[^\\s]+"))) throw BusinessException.bad("MEETING_LINK_REQUIRED","Vui lòng nhập liên kết họp HTTP hoặc HTTPS");
  var until=r.repeatUntil()==null?r.startTime().toLocalDate():r.repeatUntil();
  if(until.isBefore(r.startTime().toLocalDate())||until.isAfter(r.startTime().toLocalDate().plusWeeks(12).minusDays(1))) throw BusinessException.bad("INVALID_REPEAT","Lặp hằng tuần tối đa 12 tuần, tính cả tuần đầu");
  int minutes=configs.get("SLOT_MINUTES"),count=0; List<Skipped> skipped=new ArrayList<>();
  for(var start=r.startTime();!start.toLocalDate().isAfter(until);start=start.plusWeeks(1)) {
   var limit=r.endTime().plusWeeks(java.time.temporal.ChronoUnit.WEEKS.between(r.startTime(),start));
   for(var at=start;!at.plusMinutes(minutes).isAfter(limit);at=at.plusMinutes(minutes)) {
    var end=at.plusMinutes(minutes); String error=at.isBefore(time.now())?"Khung giờ nằm trong quá khứ":slots.existsByLecturerIdAndStartTimeLessThanAndEndTimeGreaterThan(owner,end,at)?"Trùng khung giờ đã có":null;
    if(error!=null) { skipped.add(new Skipped(at,error)); continue; }
    var s=new AvailabilitySlot(); s.lecturerId=owner; s.startTime=at; s.endTime=end; s.mode=r.mode(); s.location=r.location(); s.meetingLink=r.meetingLink(); s.createdAt=time.now(); slots.saveAndFlush(s); count++;
   }
  }
  if(count==0) throw BusinessException.conflict("NO_VALID_SLOTS",skipped.isEmpty()?"Khoảng thời gian không đủ một khung theo cấu hình":skipped.get(0).reason());
  return new SlotReport(count,skipped);
 }
 @Transactional public void state(Long owner,Long id,SlotStatus next) {
  var s=owned(owner,id); if((s.status!=SlotStatus.OPEN&&s.status!=SlotStatus.CLOSED)||(next!=SlotStatus.OPEN&&next!=SlotStatus.CLOSED)) throw BusinessException.conflict("SLOT_IN_USE","Khung giờ đang có lịch hẹn; hãy hủy lịch trước"); s.status=next;
 }
 @Transactional public void delete(Long owner,Long id) { var s=owned(owner,id); if((s.status!=SlotStatus.OPEN&&s.status!=SlotStatus.CLOSED)||appointments.existsBySlotId(id)||topics.existsBySlotId(id)) throw BusinessException.conflict("SLOT_HAS_HISTORY","Khung giờ đã có lịch hẹn chỉ được đóng"); slots.delete(s); }
 private AvailabilitySlot owned(Long owner,Long id) { var s=slots.lock(id).orElseThrow(BusinessException::missing); if(!s.lecturerId.equals(owner)) throw BusinessException.forbidden("NOT_OWNER","Khung giờ không thuộc về bạn"); return s; }
 @Transactional(readOnly=true) public PageResult<SlotView> visible(Long lecturer,Pageable page) { var p=configs.policy(); var now=time.now(); return PageResult.of(slots.visible(lecturer,now.plusHours(p.minBookHours()),now.plusDays(p.maxBookDays()),page).map(views::slot)); }
 @Transactional(readOnly=true) public PageResult<SlotView> mine(Long owner,boolean includePast,Pageable page) {
  var result=includePast?slots.findByLecturerId(owner,page):slots.findByLecturerIdAndEndTimeGreaterThanEqual(owner,time.now(),page);
  return PageResult.of(result.map(views::slot));
 }
}
