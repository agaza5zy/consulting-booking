package vn.edu.ptithcm.consulting.config;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptithcm.consulting.dto.Requests;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.service.*;
import vn.edu.ptithcm.consulting.util.Time;

@Component @Order(20) @RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {
 private final Environment environment;
 private final PasswordEncoder encoder;
 private final Time time;
 private final ConfigService configs;
 private final SlotService slotService;
 private final AuditService audit;
 private final UserRepository users;
 private final StudentRepository students;
 private final LecturerRepository lecturers;
 private final DepartmentRepository departments;
 private final ConsultingFieldRepository fields;
 private final AvailabilitySlotRepository slots;
 private final AppointmentRepository appointments;
 private final AppointmentMemberRepository members;
 private final FeedbackRepository feedback;
 private final TopicSessionRepository topics;
 private final TopicRegistrationRepository registrations;
 private final TopicFeedbackRepository topicFeedback;
 private final NotificationRepository notifications;

 private static final String MEETING="https://example.org/ptit-connect-demo";
 private static final List<String> TOPICS=List.of(
  "Định hướng thực tập CNTT","Chuẩn bị hồ sơ học bổng","Cách viết đề tài NCKH","Kỹ năng phỏng vấn",
  "Lập kế hoạch học kỳ","Kỹ năng thuyết trình","Khám phá an toàn thông tin","Chuẩn bị bảo vệ đồ án");
 private static final List<String> GIVEN=List.of("Minh An","Gia Hân","Hoàng Nam","Thanh Hà","Tuấn Kiệt","Ngọc Linh",
  "Hải Đăng","Phương Thảo","Quang Huy","Thu Trang","Đức Anh","Khánh Vy");
 private static final List<String> FAMILY=List.of("Nguyễn","Trần","Lê","Phạm","Võ","Đặng","Bùi","Hồ");

 @Override @Transactional
 public void run(String... args) {
  if(!environment.getProperty("app.demo-data",Boolean.class,false)) return;
  if(environment.acceptsProfiles(Profiles.of("prod")))
   throw new IllegalStateException("Không thể bật dữ liệu mẫu trong profile prod");
  String password=environment.getProperty("app.demo-password","DemoConnect2026");
  if(!password.matches(Requests.PASSWORD))
   throw new IllegalArgumentException("Mật khẩu dữ liệu mẫu cần chữ hoa, chữ thường, số và ít nhất 8 ký tự");
  var now=time.now().truncatedTo(ChronoUnit.SECONDS);
  var policy=configs.policy();
  String snapshot=configs.snapshot(policy);
  var departmentIds=List.of(department("CNTT","Công nghệ thông tin"),department("VT","Viễn thông"),
   department("QTKD","Quản trị kinh doanh"),department("DT","Điện tử"),department("MKT","Marketing"),department("ATTT","An toàn thông tin"));
  var fieldIds=List.of(field("Học tập"),field("Nghiên cứu khoa học"),field("Nghề nghiệp"),field("Học bổng – Du học"),field("Kỹ năng mềm"));

  var teachers=new ArrayList<Long>();
  for(int i=0;i<12;i++) teachers.add(lecturer(i,departmentIds,fieldIds,password,now));
  var learners=new ArrayList<Long>();
  // student.demo and thirty numbered accounts provide distinct logins.
  for(int i=0;i<=30;i++) learners.add(student(i,departmentIds,password,now));

  for(int i=0;i<teachers.size()-1;i++) replenish(teachers.get(i),i,now,policy);
  seedAppointments(teachers,learners,fieldIds,now,policy,snapshot);
  seedTopics(teachers,learners,fieldIds,now,policy,snapshot);
  welcome(teachers.get(0),now);
  welcome(learners.get(0),now);
  users.findByEmail(environment.getProperty("app.bootstrap-email","")).ifPresent(admin->welcome(admin.id,now));
 }

 private Integer department(String code,String name) {
  return departments.findAll().stream().filter(d->d.code.equalsIgnoreCase(code)).findFirst().orElseGet(()->{
   var d=new Department(); d.code=code; d.name=name; return departments.save(d);
  }).id;
 }
 private Integer field(String name) {
  return fields.findAll().stream().filter(f->f.name.equalsIgnoreCase(name)).findFirst().orElseGet(()->{
   var f=new ConsultingField(); f.name=name; f.active=true; return fields.save(f);
  }).id;
 }

 private Long lecturer(int i,List<Integer> departmentIds,List<Integer> fieldIds,String password,LocalDateTime now) {
  String email=i==0?"lecturer.demo@ptit.demo":"gv"+number(i)+"@ptit.demo";
  String code="GVDEMO1"+number(i);
  var existing=users.findByEmail(email);
  if(existing.isPresent()) {
   var profile=lecturers.findById(existing.get().id).orElseThrow(()->demoCollision(email));
   if(!code.equals(profile.lecturerCode)) throw demoCollision(email);
   return profile.id;
  }
  var u=user(email,Role.LECTURER,i,password,now);
  if(i==11) u.status=UserStatus.LOCKED;
  users.save(u);
  var profile=new Lecturer();
  profile.id=u.id; profile.lecturerCode=code; profile.departmentId=departmentIds.get(i%departmentIds.size());
  profile.academicTitle=List.of("TS.","ThS.","PGS.TS.").get(i%3); profile.officeRoom="A"+(201+i);
  profile.bio="Hồ sơ minh họa. Hỗ trợ sinh viên lên kế hoạch học tập, thực tập và phát triển đề tài.";
  for(int j=0;j<=i%3;j++) profile.fieldIds.add(fieldIds.get((i+j)%fieldIds.size()));
  lecturers.save(profile);
  if(i==0) {
   var cutoff=now.minusDays(configs.get("SLOT_RETENTION_DAYS"));
   for(int days=1;days<=3;days++) fixtureSlot(u.id,cutoff.minusDays(days),now,SlotStatus.OPEN);
  }
  audit.log(u.id,"DEMO_ACCOUNT","USER",u.id,"Tạo hồ sơ giảng viên mẫu");
  return u.id;
 }

 private Long student(int i,List<Integer> departmentIds,String password,LocalDateTime now) {
  String email=i==0?"student.demo@ptit.demo":"sv"+number(i)+"@ptit.demo";
  String code="SVDEMO1"+number(i);
  var existing=users.findByEmail(email);
  if(existing.isPresent()) {
   var profile=students.findById(existing.get().id).orElseThrow(()->demoCollision(email));
   if(!code.equals(profile.studentCode)) throw demoCollision(email);
   return profile.id;
  }
  var u=users.save(user(email,Role.STUDENT,12+i,password,now));
  var profile=new Student();
  profile.id=u.id; profile.studentCode=code; profile.className="D26PTIT"+number(i%6+1);
  profile.departmentId=departmentIds.get(i%departmentIds.size());
  if(i==30) profile.bookingBlockedUntil=now.plusDays(7);
  if(i==29) profile.noShowCount=2;
  students.save(profile);
  audit.log(u.id,"DEMO_ACCOUNT","USER",u.id,"Tạo hồ sơ sinh viên mẫu");
  return u.id;
 }

 private IllegalStateException demoCollision(String email) {
  return new IllegalStateException("Địa chỉ mẫu đã được dùng bởi hồ sơ khác: "+email);
 }
 private User user(String email,Role role,int i,String password,LocalDateTime now) {
  var user=new User();
  user.email=email; user.role=role; user.fullName=FAMILY.get(i%FAMILY.size())+" "+GIVEN.get(i%GIVEN.size())+" (Mẫu)";
  user.passwordHash=encoder.encode(password); user.mustChangePassword=false; user.createdAt=now;
  return user;
 }
 private String number(int n) { return String.format(Locale.ROOT,"%02d",n); }

 private void replenish(Long teacher,int index,LocalDateTime now,ConfigService.Policy policy) {
  if(users.findById(teacher).orElseThrow().status!=UserStatus.ACTIVE) return;
  var min=now.plusHours(policy.minBookHours());
  var max=now.plusDays(policy.maxBookDays());
  if(slots.countByLecturerIdAndStatusAndStartTimeBetween(teacher,SlotStatus.OPEN,min,max)>=8) return;
  for(int offset=0;offset<10;offset++) {
   var start=min.toLocalDate().plusDays(1+offset*2L).atTime(9+index%3,0);
   if(start.isAfter(max)) break;
   int count=2;
   var end=start.plusMinutes(count*(long)policy.slotMinutes());
   if(slots.existsByLecturerIdAndStartTimeLessThanAndEndTimeGreaterThan(teacher,end,start)) continue;
   var mode=Mode.values()[(index+offset)%Mode.values().length];
   slotService.create(teacher,new Requests.Slots(start,end,mode,mode==Mode.ONLINE?null:"Phòng A"+(201+index),
    mode==Mode.OFFLINE?null:MEETING,null));
   if(offset==6) slots.findByLecturerIdAndStartTime(teacher,start).orElseThrow().status=SlotStatus.CLOSED;
  }
 }

 private void seedAppointments(List<Long> teachers,List<Long> learners,List<Integer> fieldIds,LocalDateTime now,
                               ConfigService.Policy policy,String snapshot) {
  var states=AppointmentStatus.values();
  for(int i=0;i<states.length;i++) {
   var state=states[i];
   var start=state==AppointmentStatus.PENDING||state==AppointmentStatus.CONFIRMED
    ?future(now,policy,i+2):now.minusDays(4+i);
   Long learner=i==0||i==6?learners.get(0):learners.get(i+1);
   appointment("LHDEMO"+number(i),teachers.get(i),learner,fieldIds.get(i%fieldIds.size()),state,start,now,snapshot,false);
  }
  for(int i=0;i<31;i++) {
   var a=appointment("LHDEMOH"+number(i),teachers.get(i%11),learners.get(i%learners.size()),fieldIds.get(i%fieldIds.size()),
    AppointmentStatus.COMPLETED,now.minusDays(5+i).withHour(13).withMinute(0),now,snapshot,false);
   review(a,i);
  }
  var groupStates=List.of(AppointmentStatus.PENDING,AppointmentStatus.PENDING,AppointmentStatus.PENDING,
                          AppointmentStatus.CONFIRMED,AppointmentStatus.COMPLETED);
  for(int i=0;i<groupStates.size();i++) {
   var state=groupStates.get(i);
   Long lead=learners.get(i+10);
   var start=state==AppointmentStatus.COMPLETED?now.minusDays(3):future(now,policy,i+6).withMinute(15);
   var a=appointment("LHDEMOG"+number(i),teachers.get(i),lead,fieldIds.get(i%fieldIds.size()),state,start,now,snapshot,true);
   if(members.findByAppointmentIdAndStudentId(a.id,lead).isEmpty()) {
    member(a,lead,AppointmentMember.Role.LEADER,AppointmentMember.Status.ACCEPTED);
    member(a,learners.get(i==0?0:16+i),AppointmentMember.Role.MEMBER,
     i==0?AppointmentMember.Status.INVITED:i==2?AppointmentMember.Status.DECLINED:AppointmentMember.Status.ACCEPTED);
    if(policy.groupMaxMembers()>2)
     member(a,learners.get(23+i),AppointmentMember.Role.MEMBER,AppointmentMember.Status.ACCEPTED);
    if(i==0) notice(learners.get(0),a.id,null,"GROUP_INVITED","Lời mời tư vấn nhóm","Bạn được mời tham gia tư vấn đồ án.",now);
   }
   if(state==AppointmentStatus.COMPLETED) review(a,i+1);
  }
 }

 private Appointment appointment(String code,Long teacher,Long learner,Integer field,AppointmentStatus status,
                                 LocalDateTime start,LocalDateTime now,String snapshot,boolean group) {
  var existing=appointments.findByCode(code);
  if(existing.isPresent()) return existing.get();
  var slotStatus=switch(status) {
   case PENDING -> SlotStatus.HELD;
   case CONFIRMED, COMPLETED, NO_SHOW, IN_PROGRESS -> SlotStatus.BOOKED;
   default -> SlotStatus.OPEN;
  };
  var slot=fixtureSlot(teacher,start,now,slotStatus);
  var a=new Appointment();
  a.code=code; a.studentId=learner; a.lecturerId=teacher; a.slotId=slot.id; a.fieldId=field;
  a.topic=group?"Tư vấn tiến độ đồ án nhóm":"Tư vấn kế hoạch học tập";
  a.description="Lịch minh họa cho môi trường phát triển."; a.mode=Mode.OFFLINE; a.group=group; a.status=status;
  a.policySnapshot=snapshot; a.createdAt=start.isBefore(now)?start.minusDays(2):now; a.updatedAt=a.createdAt;
  if(status==AppointmentStatus.COMPLETED) { a.resultNote="Đã thống nhất kế hoạch và các mốc cần hoàn thành."; a.followUpNote="Gửi lại bản cập nhật sau một tuần."; }
  if(status==AppointmentStatus.REJECTED) a.rejectReason="Giảng viên có lịch công tác.";
  if(status==AppointmentStatus.CANCELLED) { a.cancelReason="Sinh viên đổi kế hoạch."; a.cancelledBy=learner; }
  appointments.save(a);
  audit.log(learner,"DEMO_APPOINTMENT","APPOINTMENT",a.id,"Tạo lịch tư vấn mẫu");
  return a;
 }

 private void member(Appointment a,Long student,AppointmentMember.Role role,AppointmentMember.Status status) {
  var m=new AppointmentMember();
  m.appointmentId=a.id; m.studentId=student; m.role=role; m.status=status; m.createdAt=a.createdAt;
  if(status!=AppointmentMember.Status.INVITED) m.respondedAt=a.createdAt;
  members.save(m);
 }
 private void review(Appointment a,int index) {
  if(feedback.existsByAppointmentId(a.id)) return;
  var f=new Feedback();
  f.appointmentId=a.id; f.rating=List.of(3,4,5,4,5).get(index%5);
  f.comment="Được hướng dẫn cụ thể về các việc cần làm tiếp theo.";
  f.createdAt=slots.findById(a.slotId).orElseThrow().endTime.plusHours(1);
  feedback.save(f);
 }

 private void seedTopics(List<Long> teachers,List<Long> learners,List<Integer> fieldIds,LocalDateTime now,
                         ConfigService.Policy policy,String snapshot) {
  for(int i=0;i<TOPICS.size();i++) {
   String code="TDDEMO"+number(i);
   if(topics.existsByCode(code)) continue;
   var t=new TopicSession();
   t.code=code; t.lecturerId=teachers.get(i); t.fieldId=fieldIds.get((i+2)%fieldIds.size());
   t.topic=TOPICS.get(i); t.tags=List.of("thực tập","học bổng","nghiên cứu","kỹ năng").get(i%4);
   t.description="Buổi tư vấn mẫu để trao đổi câu hỏi và thống nhất các bước chuẩn bị.";
   t.mode=i%2==0?Mode.OFFLINE:Mode.ONLINE;
   t.location=t.mode==Mode.OFFLINE?"Phòng A"+(201+i):null;
   t.meetingLink=t.mode==Mode.ONLINE?MEETING:null;
   t.maxParticipants=Math.min(policy.topicMaxParticipants(),List.of(10,6,3,8,6,8,10,12).get(i));
   t.minParticipants=i==3?Math.min(3,t.maxParticipants):1;
   t.status=switch(i) { case 2 -> TopicSession.Status.FULL; case 4 -> TopicSession.Status.CANCELLED;
    case 5 -> TopicSession.Status.COMPLETED; default -> TopicSession.Status.OPEN; };
   var start=i==3?now.plusHours(policy.topicRegisterBeforeHours()).plusMinutes(20)
    :i==4||i==5?now.minusDays(i-1):future(now,policy,i+4).withMinute(45);
   var slot=fixtureSlot(t.lecturerId,start,now,t.status==TopicSession.Status.CANCELLED?SlotStatus.OPEN:SlotStatus.BOOKED);
   t.slotId=slot.id; t.registrationDeadline=slot.startTime.minusHours(policy.topicRegisterBeforeHours());
   t.policySnapshot=snapshot;
   t.createdAt=t.registrationDeadline.isBefore(now)?t.registrationDeadline.minusDays(1):now;
   t.updatedAt=t.createdAt;
   if(i==4) t.cancelReason="Giảng viên bận lịch công tác.";
   if(i==5) t.resultNote="Đã thực hành trình bày và phản hồi theo từng nhóm câu hỏi.";
   topics.save(t);
   audit.log(t.lecturerId,"TOPIC_CREATED","TOPIC_SESSION",t.id,"Tạo buổi theo chủ đề mẫu");
   int count=switch(i) { case 1 -> t.maxParticipants-1; case 2 -> t.maxParticipants; case 3 -> 1; case 5 -> Math.min(6,t.maxParticipants); default -> 2; };
   for(int j=0;j<Math.min(count,t.maxParticipants);j++) {
    var r=new TopicRegistration();
    r.topicSessionId=t.id; r.studentId=learners.get((i*3+j)%28);
    r.status=i==4?TopicRegistration.Status.CANCELLED:i==5?(j==0?TopicRegistration.Status.NO_SHOW:TopicRegistration.Status.ATTENDED):TopicRegistration.Status.REGISTERED;
    r.question=j%2==0?"Cần chuẩn bị tài liệu gì trước buổi tư vấn?":null;
    r.createdAt=t.createdAt; r.updatedAt=r.createdAt;
    registrations.save(r);
    if(r.status==TopicRegistration.Status.ATTENDED) {
     var f=new TopicFeedback();
     f.registrationId=r.id; f.rating=(byte)(3+j%3); f.comment="Có ví dụ thực hành dễ hiểu.";
     f.createdAt=slot.endTime.plusHours(1); topicFeedback.save(f);
    }
   }
   if(i==0) notice(learners.get(0),null,t.id,"TOPIC_REGISTERED","Đã đăng ký chủ đề",t.topic,now);
  }
 }

 private LocalDateTime future(LocalDateTime now,ConfigService.Policy policy,int days) {
  long lead=Math.max(policy.minBookHours(),policy.topicRegisterBeforeHours());
  return now.plusHours(lead).plusDays(days).withHour(18).withMinute(0).withSecond(0);
 }
 private AvailabilitySlot fixtureSlot(Long teacher,LocalDateTime start,LocalDateTime now,SlotStatus status) {
  while(slots.existsByLecturerIdAndStartTimeLessThanAndEndTimeGreaterThan(teacher,start.plusMinutes(30),start))
   start=start.plusMinutes(30);
  var slot=new AvailabilitySlot();
  slot.lecturerId=teacher; slot.startTime=start; slot.endTime=start.plusMinutes(30);
  slot.createdAt=start.isBefore(now)?start.minusDays(2):now;
  slot.location="PTIT · Phòng tư vấn"; slot.meetingLink=MEETING; slot.mode=Mode.BOTH; slot.status=status;
  return slots.save(slot);
 }
 private void welcome(Long user,LocalDateTime now) {
  if(notifications.existsByUserIdAndType(user,"DEMO_WELCOME")) return;
  notice(user,null,null,"DEMO_WELCOME","Chào mừng đến PTIT Connect","Dữ liệu mẫu đã sẵn sàng để trải nghiệm.",now);
  notice(user,null,null,"DEMO_GUIDE","Khám phá không gian tư vấn","Bạn có thể xem lịch cá nhân, lịch nhóm và buổi theo chủ đề.",now);
 }
 private void notice(Long user,Long appointment,Long topic,String type,String title,String content,LocalDateTime now) {
  var n=new Notification();
  n.userId=user; n.appointmentId=appointment; n.topicSessionId=topic; n.type=type;
  n.title=title; n.content=content; n.createdAt=now; notifications.save(n);
 }
}
