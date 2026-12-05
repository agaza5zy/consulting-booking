package vn.edu.ptithcm.consulting;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.containers.MySQLContainer;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.entity.Role;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.service.*;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.security.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;
@SpringBootTest(properties={"app.jwt-secret=test-secret-at-least-thirty-two-bytes-long","app.scheduling-enabled=false","app.demo-data=false","app.bootstrap-email=","app.bootstrap-password="})
@AutoConfigureMockMvc @Testcontainers @Import(BusinessRulesIT.ClockConfig.class)
class BusinessRulesIT {
 @Container static final MySQLContainer<?> MYSQL=new MySQLContainer<>("mysql:8.0.44").withDatabaseName("consulting_booking").withCommand("--character-set-server=utf8mb4","--collation-server=utf8mb4_unicode_ci");
 @DynamicPropertySource static void db(DynamicPropertyRegistry p) { p.add("spring.datasource.url",MYSQL::getJdbcUrl);p.add("spring.datasource.username",MYSQL::getUsername);p.add("spring.datasource.password",MYSQL::getPassword); }
 @TestConfiguration static class ClockConfig { @Bean @Primary MutableClock testClock() { return new MutableClock(); } }
 @Autowired MutableClock clock; @Autowired JdbcTemplate jdbc; @Autowired TransactionTemplate tx; @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 @Autowired jakarta.persistence.EntityManagerFactory entityManagerFactory;
 @Autowired UserRepository users; @Autowired StudentRepository students; @Autowired LecturerRepository lecturers; @Autowired AvailabilitySlotRepository slots; @Autowired AppointmentRepository appointments; @Autowired NotificationRepository notices; @Autowired ActivityLogRepository logs; @Autowired FeedbackRepository feedback;
 @Autowired AppointmentService booking; @Autowired SlotService slotService; @Autowired AuthService auth; @Autowired AccountService accounts; @Autowired ProfileService profiles; @Autowired CatalogService catalog; @Autowired ConfigService configs; @Autowired StatsService stats; @Autowired ImportService imports; @Autowired FileService files; @Autowired JwtService jwt; @Autowired PasswordEncoder encoder;
 @MockitoBean JavaMailSender mail;
 Long student,student2,lecturer,lecturer2,admin; String hash;
 static final AtomicInteger IDS=new AtomicInteger();
 LocalDateTime now() { return LocalDateTime.ofInstant(clock.instant(),clock.getZone()); }
 @BeforeEach void setup() {
  clock.set(Instant.parse("2026-11-14T10:00:00Z"));
  for(String t:List.of("feedbacks","notifications","topic_sessions","appointments","availability_slots","lecturer_fields","students","lecturers","users","activity_logs")) jdbc.update("delete from "+t);
  int[] defaults={3,24,30,30,12,24,3,14};String[] keys={"MAX_ACTIVE_PER_STUDENT","MIN_BOOK_HOURS","MAX_BOOK_DAYS","SLOT_MINUTES","CANCEL_BEFORE_HOURS","RESPOND_HOURS","NO_SHOW_LIMIT","BLOCK_DAYS"};for(int i=0;i<keys.length;i++)jdbc.update("update system_configs set config_value=? where config_key=?",Integer.toString(defaults[i]),keys[i]);
  jdbc.update("update consulting_fields set is_active=1");
  hash=encoder.encode("Password1");student=user(Role.STUDENT);student2=user(Role.STUDENT);lecturer=user(Role.LECTURER);lecturer2=user(Role.LECTURER);admin=user(Role.ADMIN);clearInvocations(mail);
 }
 Long user(Role role) { return tx.execute(s->{ int n=IDS.incrementAndGet();var u=new User();u.email="user"+n+"@ptit.edu.vn";u.fullName="Người dùng "+n;u.phone=String.format("%010d",n);u.passwordHash=hash;u.role=role;u.createdAt=now();users.saveAndFlush(u);if(role==Role.STUDENT){var st=new Student();st.id=u.id;st.studentCode="SV"+n;students.saveAndFlush(st);}if(role==Role.LECTURER){var l=new Lecturer();l.id=u.id;l.lecturerCode="GV"+n;lecturers.saveAndFlush(l);}return u.id;}); }
 Long slot(Long owner,int hours) { return slot(owner,now().plusHours(hours)); }
 Long slot(Long owner,LocalDateTime start) { var s=new AvailabilitySlot();s.lecturerId=owner;s.startTime=start;s.endTime=start.plusMinutes(30);s.mode=Mode.BOTH;s.location="A101";s.meetingLink="https://meet.example.test/room";s.createdAt=now();return slots.saveAndFlush(s).id; }
 Long book(Long who,Long sid) { return booking.book(who,new Book(sid,1,"Tư vấn học tập","Nội dung",Mode.OFFLINE)).id(); }
 void confirm(Long id) { booking.decide(lecturer,id,new Decision("ACCEPT",null)); }
 void start(Long sid) { clock.set(slots.findById(sid).orElseThrow().startTime.atZone(clock.getZone()).toInstant()); }
 Actor actor(Long id,Role role) { return new Actor(id,role); }
 void error(String code,org.assertj.core.api.ThrowableAssert.ThrowingCallable call) { assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.errorCode).isEqualTo(code)); }
 String token(Long id) { return jwt.issue(users.findById(id).orElseThrow()); }
 @Test void BR_A1_registrationForcesStudentAndRejectsDuplicates() throws Exception {
  var body=new HashMap<String,Object>();body.put("email","new@ptit.edu.vn");body.put("fullName","Sinh viên mới");body.put("phone","0999999999");body.put("studentCode","N2026001");body.put("password","Password1");body.put("confirmPassword","Password1");body.put("role","ADMIN");
  mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsBytes(body))).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("STUDENT")).andExpect(jsonPath("$.passwordHash").doesNotExist());
  mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsBytes(body))).andExpect(status().isConflict());
  body.put("phone","123");mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsBytes(body))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
 }
 @Test void BR_A2_fiveFailuresPersistAndUnlockAfterFifteenMinutes() {
  error("INVALID_CREDENTIALS",()->auth.login(new Login("unknown@ptit.edu.vn","wrong"),"127.0.0.1"));
  String email=users.findById(student).orElseThrow().email;for(int i=0;i<5;i++)error("INVALID_CREDENTIALS",()->auth.login(new Login(email,"wrong"),"127.0.0.1"));
  assertThat(users.findById(student).orElseThrow().failedLoginCount).isEqualTo(5);error("INVALID_CREDENTIALS",()->auth.login(new Login(email,"Password1"),"127.0.0.1"));
  clock.set(clock.instant().plusSeconds(900));assertThat(auth.login(new Login(email,"Password1"),"127.0.0.1").token()).isNotBlank();assertThat(users.findById(student).orElseThrow().failedLoginCount).isZero();
  accounts.status(admin,student,UserStatus.LOCKED);error("ACCOUNT_LOCKED",()->auth.login(new Login(email,"Password1"),"127.0.0.1"));
 }
 @Test void BR_A3_jwtExpiresAtEightHoursAndRejectsTampering() {
  String token=token(student);assertThat(jwt.parse(token).id()).isEqualTo(student);assertThat(encoder.matches("Password1",users.findById(student).orElseThrow().passwordHash)).isTrue();
  assertThatThrownBy(()->jwt.parse(token.substring(0,token.length()-5)+"badxx")).isInstanceOf(IllegalArgumentException.class);clock.set(clock.instant().plusSeconds(28800));assertThatThrownBy(()->jwt.parse(token)).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void BR_A4_resetStoresOnlyHashIsSingleUseAndExpires() {
  auth.change(student,new ChangePassword("Password1","Changed123"));error("WRONG_PASSWORD",()->auth.change(student,new ChangePassword("wrong","Changed456")));
  tx.executeWithoutResult(s->{var u=users.findById(student).orElseThrow();u.resetTokenHash=AuthService.tokenHash("raw-token");u.resetTokenExpiresAt=now().plusMinutes(30);});
  auth.reset(new Reset("raw-token","Reset1234"));error("INVALID_RESET_TOKEN",()->auth.reset(new Reset("raw-token","Reset5678")));
  tx.executeWithoutResult(s->{var u=users.findById(student).orElseThrow();u.resetTokenHash=AuthService.tokenHash("expired");u.resetTokenExpiresAt=now();});error("INVALID_RESET_TOKEN",()->auth.reset(new Reset("expired","Reset5678")));
  auth.forgot(users.findById(student).orElseThrow().email);assertThat(users.findById(student).orElseThrow().resetTokenHash).hasSize(64);auth.forgot("missing@ptit.edu.vn");
  var capture=org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);verify(mail,timeout(5000).atLeastOnce()).send(capture.capture());String text=capture.getValue().getText();assertThat(text).contains("/reset-password#token=").doesNotContain("?token=");String raw=text.substring(text.lastIndexOf("#token=")+7);assertThat(AuthService.tokenHash(raw)).isEqualTo(users.findById(student).orElseThrow().resetTokenHash);
 }
 @Test void BR_A5_temporaryPasswordAllowsOnlyPasswordChange() throws Exception {
  tx.executeWithoutResult(s->users.findById(lecturer).orElseThrow().mustChangePassword=true);String token=token(lecturer);
  mvc.perform(get("/api/me").header("Authorization","Bearer "+token)).andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("MUST_CHANGE_PASSWORD"));
  mvc.perform(post("/api/auth/change-password").header("Authorization","Bearer "+token).contentType("application/json").content("{\"oldPassword\":\"Password1\",\"newPassword\":\"Changed123\"}")).andExpect(status().isOk());
  mvc.perform(get("/api/me").header("Authorization","Bearer "+token)).andExpect(status().isOk());
 }
 @Test void BR_A6_profileUpdatesOnlyPermittedFields() {
  var before=users.findById(student).orElseThrow();profiles.edit(student,new Profile("Tên mới","0988888888","D26","https://example.test/a.png",null,null,null,null));var after=profiles.me(student);assertThat(after.fullName()).isEqualTo("Tên mới");assertThat(after.email()).isEqualTo(before.email);
  profiles.edit(lecturer,new Profile("Không được đổi",null,null,null,"TS.","A203","Giới thiệu",Set.of(1)));assertThat(profiles.me(lecturer).fullName()).isNotEqualTo("Không được đổi");assertThat(profiles.me(lecturer).fieldIds()).contains(1);
  jdbc.update("update consulting_fields set is_active=0 where id=1");error("FIELD_INACTIVE",()->profiles.edit(lecturer,new Profile(null,null,null,null,null,null,null,Set.of(1))));
 }
 @Test void BR_S1_splitsRangeAndDiscardsRemainder() {
  var start=now().plusDays(2);var report=slotService.create(lecturer,new Slots(start,start.plusMinutes(75),Mode.OFFLINE,"A101",null,null));assertThat(report.created()).isEqualTo(2);
  error("LOCATION_REQUIRED",()->slotService.create(lecturer,new Slots(start,start.plusHours(1),Mode.BOTH,null,null,null)));
 }
 @Test void BR_S2_rejectsPastAndOverlappingSlotsButAllowsAdjacent() {
  Long id=slot(lecturer,48);var s=slots.findById(id).orElseThrow();error("NO_VALID_SLOTS",()->slotService.create(lecturer,new Slots(s.startTime,s.endTime,Mode.OFFLINE,"A101",null,null)));
  assertThat(slotService.create(lecturer,new Slots(s.endTime,s.endTime.plusMinutes(30),Mode.OFFLINE,"A101",null,null)).created()).isOne();error("NO_VALID_SLOTS",()->slotService.create(lecturer,new Slots(now().minusHours(2),now().minusHours(1),Mode.OFFLINE,"A101",null,null)));
 }
 @Test void BR_S3_weeklyRepeatReportsSkippedAndEnforcesTwelveWeeks() {
  var at=now().plusDays(2);slot(lecturer,at);var r=slotService.create(lecturer,new Slots(at,at.plusHours(1),Mode.OFFLINE,"A101",null,at.toLocalDate().plusWeeks(1)));assertThat(r.created()).isEqualTo(3);assertThat(r.skipped()).hasSize(1);
  error("INVALID_REPEAT",()->slotService.create(lecturer,new Slots(at,at.plusHours(1),Mode.OFFLINE,"A101",null,at.toLocalDate().plusWeeks(12))));
 }
 @Test void BR_S4_heldCannotCloseAndHistoricalSlotCannotDelete() {
  Long sid=slot(lecturer,48),id=book(student,sid);error("SLOT_IN_USE",()->slotService.state(lecturer,sid,SlotStatus.CLOSED));booking.cancel(actor(student,Role.STUDENT),id,new Cancel("Đổi kế hoạch"));error("SLOT_HAS_HISTORY",()->slotService.delete(lecturer,sid));slotService.state(lecturer,sid,SlotStatus.CLOSED);slotService.state(lecturer,sid,SlotStatus.OPEN);
  Long empty=slot(lecturer,72);slotService.delete(lecturer,empty);assertThat(slots.existsById(empty)).isFalse();error("NOT_OWNER",()->slotService.state(lecturer2,sid,SlotStatus.CLOSED));
 }
 @Test void BR_S5_onlyOpenWithinBookingWindowAndActiveLecturerAreVisible() {
  slot(lecturer,2);Long good=slot(lecturer,24);slot(lecturer,31*24);Long closed=slot(lecturer,48);slotService.state(lecturer,closed,SlotStatus.CLOSED);assertThat(slotService.visible(lecturer,PageRequest.of(0,10)).content()).extracting(v->v.id()).containsExactly(good);
  accounts.status(admin,lecturer,UserStatus.LOCKED);assertThat(slotService.visible(lecturer,PageRequest.of(0,10)).content()).isEmpty();
 }
 @Test void BR_B1_checksAvailabilityBeforeBlockAndRollsBack() {
  Long sid=slot(lecturer,48);tx.executeWithoutResult(s->students.findById(student).orElseThrow().bookingBlockedUntil=now().plusDays(1));error("BOOKING_BLOCKED",()->book(student,sid));assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.OPEN);assertThat(appointments.count()).isZero();
  slotService.state(lecturer,sid,SlotStatus.CLOSED);error("SLOT_NOT_AVAILABLE",()->book(student,sid));
 }
 @Test void BR_B1_enforcesLeadTimeMaximumAndOverlapInOrder() {
  error("INVALID_LEAD_TIME",()->book(student,slot(lecturer,23)));error("INVALID_LEAD_TIME",()->book(student,slot(lecturer,721)));
  book(student,slot(lecturer,48));error("TIME_CONFLICT",()->book(student,slot(lecturer2,48)));book(student,slot(lecturer,72));book(student,slot(lecturer,96));error("MAX_ACTIVE_EXCEEDED",()->book(student,slot(lecturer2,120)));
 }
 @Test void BR_B1_validatesModeTopicAndActiveFieldAfterPolicyChecks() {
  Long sid=slot(lecturer,48);error("INVALID_MODE",()->booking.book(student,new Book(sid,1,"Chủ đề",null,Mode.BOTH)));error("VALIDATION_ERROR",()->booking.book(student,new Book(sid,1," ",null,Mode.OFFLINE)));jdbc.update("update consulting_fields set is_active=0 where id=1");error("FIELD_INACTIVE",()->book(student,sid));
 }
 @Test void BR_B2_createsPendingHeldCodeAndLecturerNotice() {
  Long sid=slot(lecturer,48),id=book(student,sid);var a=appointments.findById(id).orElseThrow();assertThat(a.code).matches("LH2026[0-9]{4,}");assertThat(a.status).isEqualTo(AppointmentStatus.PENDING);assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.HELD);assertThat(notices.findAll()).anyMatch(n->n.userId.equals(lecturer)&&n.type.equals("NEW_REQUEST"));
 }
 @Test void BR_B3_validatesMagicAndRestrictsDownloadToParticipants() throws Exception {
  Long id=book(student,slot(lecturer,48));var file=new MockMultipartFile("file","../document.pdf","application/pdf","%PDF-1.7 test".getBytes());files.upload(actor(student,Role.STUDENT),id,file);assertThat(files.download(actor(lecturer,Role.LECTURER),id).name()).endsWith(".pdf");assertThat(files.download(actor(admin,Role.ADMIN),id).resource().exists()).isTrue();error("NOT_OWNER",()->files.download(actor(student2,Role.STUDENT),id));error("INVALID_FILE",()->FileService.validate("a.pdf","application/pdf",new byte[]{1,2,3}));error("INVALID_FILE",()->FileService.validate("a.exe","application/pdf","%PDF-1.7".getBytes()));
 }
 @Test void BR_B4_concurrentSameSlotHasExactlyOneWinner() throws Exception {
  Long sid=slot(lecturer,48);var studentsIds=new ArrayList<Long>();for(int i=0;i<8;i++)studentsIds.add(user(Role.STUDENT));var pool=Executors.newFixedThreadPool(8);var ready=new CountDownLatch(8);var go=new CountDownLatch(1);var futures=new ArrayList<Future<String>>();
  try { for(Long who:studentsIds)futures.add(pool.submit(()->{ready.countDown();go.await();try{book(who,sid);return "OK";}catch(BusinessException e){return e.errorCode;}}));assertThat(ready.await(10,TimeUnit.SECONDS)).isTrue();go.countDown();var results=new ArrayList<String>();for(var f:futures)results.add(f.get(30,TimeUnit.SECONDS));assertThat(results).filteredOn(v->v.equals("OK")).hasSize(1);assertThat(results).filteredOn(v->v.equals("SLOT_NOT_AVAILABLE")).hasSize(7);assertThat(appointments.count()).isOne(); }
  finally { go.countDown();pool.shutdownNow(); }
 }
 @Test void BR_B4_databaseUniqueGeneratedColumnBlocksBypass() {
  Long sid=slot(lecturer,48);book(student,sid);assertThatThrownBy(()->jdbc.update("insert into appointments(code,student_id,lecturer_id,slot_id,topic,mode,status,created_at,policy_snapshot) values (?,?,?,?,?,'OFFLINE','PENDING',?,?)","BYPASS",student2,lecturer,sid,"Chủ đề",now(),configs.snapshot(configs.policy()))).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
 }
 @Test void BR_B1_concurrentDifferentSlotsCannotExceedStudentLimit() throws Exception {
  var ids=new ArrayList<Long>();for(int i=0;i<8;i++)ids.add(slot(i%2==0?lecturer:lecturer2,48+i));var pool=Executors.newFixedThreadPool(8);var go=new CountDownLatch(1);var futures=new ArrayList<Future<String>>();
  try { for(Long sid:ids)futures.add(pool.submit(()->{go.await();try{book(student,sid);return "OK";}catch(BusinessException e){return e.errorCode;}}));go.countDown();var results=new ArrayList<String>();for(var f:futures)results.add(f.get(30,TimeUnit.SECONDS));assertThat(results).filteredOn(v->v.equals("OK")).hasSize(3);assertThat(results).filteredOn(v->v.equals("MAX_ACTIVE_EXCEEDED")).hasSize(5); }
  finally { go.countDown();pool.shutdownNow(); }
 }
 @Test void BR_D1_acceptRejectAndOwnershipAreEnforced() {
  Long sid=slot(lecturer,48),id=book(student,sid);error("NOT_OWNER",()->booking.decide(lecturer2,id,new Decision("ACCEPT",null)));error("REASON_REQUIRED",()->booking.decide(lecturer,id,new Decision("REJECT"," ")));confirm(id);assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.BOOKED);
  Long sid2=slot(lecturer,72),id2=book(student,sid2);booking.decide(lecturer,id2,new Decision("REJECT","Không phù hợp lĩnh vực"));assertThat(slots.findById(sid2).orElseThrow().status).isEqualTo(SlotStatus.OPEN);
 }
 @Test void BR_D2_cancelledRequestCanNoLongerBeAccepted() { Long id=book(student,slot(lecturer,48));booking.cancel(actor(student,Role.STUDENT),id,new Cancel("Đổi kế hoạch"));error("REQUEST_NO_LONGER_VALID",()->confirm(id)); }
 @Test void BR_D3_expirationIsPerAppointmentAndIdempotent() {
  Long sid=slot(lecturer,72),id=book(student,sid);clock.set(clock.instant().plusSeconds(24*3600+1));booking.expire(id);booking.expire(id);assertThat(appointments.findById(id).orElseThrow().status).isEqualTo(AppointmentStatus.EXPIRED);assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.OPEN);assertThat(notices.findAll().stream().filter(n->n.type.equals("EXPIRED")).count()).isEqualTo(2);error("REQUEST_NO_LONGER_VALID",()->confirm(id));
 }
 @Test void BR_D3_pendingAtStartExpiresEvenBeforeRespondWindow() { Long sid=slot(lecturer,24),id=book(student,sid);start(sid);booking.expire(id);assertThat(appointments.findById(id).orElseThrow().status).isEqualTo(AppointmentStatus.EXPIRED); }
 @Test void BR_C1_cancellationAllowsExactBoundaryButRejectsOneSecondLate() {
  Long sid=slot(lecturer,48),id=book(student,sid);clock.set(slots.findById(sid).orElseThrow().startTime.minusHours(12).atZone(clock.getZone()).toInstant());booking.cancel(actor(student,Role.STUDENT),id,new Cancel("Đổi kế hoạch"));assertThat(appointments.findById(id).orElseThrow().cancelledBy).isEqualTo(student);
  Long sid2=slot(lecturer,48),id2=book(student,sid2);clock.set(slots.findById(sid2).orElseThrow().startTime.minusHours(12).plusSeconds(1).atZone(clock.getZone()).toInstant());error("CANCEL_TOO_LATE",()->booking.cancel(actor(student,Role.STUDENT),id2,new Cancel("Đổi kế hoạch")));
 }
 @Test void BR_C2_lockingLecturerCancelsNearFutureAndClosesSlot() { Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);clock.set(slots.findById(sid).orElseThrow().startTime.minusHours(1).atZone(clock.getZone()).toInstant());accounts.status(admin,lecturer,UserStatus.LOCKED);var a=appointments.findById(id).orElseThrow();assertThat(a.status).isEqualTo(AppointmentStatus.CANCELLED);assertThat(a.cancelledBy).isEqualTo(admin);assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.CLOSED); }
 @Test void BR_E1_reminderWindowsSendOnceAndOneHourMarksBothFlags() { Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);clock.set(slots.findById(sid).orElseThrow().startTime.minusMinutes(40).atZone(clock.getZone()).toInstant());booking.advanceAndRemind(id);booking.advanceAndRemind(id);var a=appointments.findById(id).orElseThrow();assertThat(a.reminder1hSent&&a.reminder24hSent).isTrue();assertThat(notices.findAll().stream().filter(n->n.type.equals("REMINDER")).count()).isEqualTo(2); }
 @Test void BR_E1_twentyFourHourReminderThenOneHourReminder() { Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);clock.set(slots.findById(sid).orElseThrow().startTime.minusHours(20).atZone(clock.getZone()).toInstant());booking.advanceAndRemind(id);assertThat(appointments.findById(id).orElseThrow().reminder1hSent).isFalse();clock.set(slots.findById(sid).orElseThrow().startTime.minusMinutes(30).atZone(clock.getZone()).toInstant());booking.advanceAndRemind(id);assertThat(notices.findAll().stream().filter(n->n.type.equals("REMINDER")).count()).isEqualTo(4); }
 @Test void BR_E2_confirmedTransitionsAtStartAndDoesNotRepeat() { Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);start(sid);booking.advanceAndRemind(id);booking.advanceAndRemind(id);assertThat(appointments.findById(id).orElseThrow().status).isEqualTo(AppointmentStatus.IN_PROGRESS); }
 @Test void BR_E3_resultRequiresStartOwnerAndNotesAndTerminalIsFinal() { Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);error("INVALID_STATE",()->booking.result(lecturer,id,new Result(AppointmentStatus.COMPLETED,"Kết quả",null)));start(sid);error("NOT_OWNER",()->booking.result(lecturer2,id,new Result(AppointmentStatus.COMPLETED,"Kết quả",null)));error("RESULT_REQUIRED",()->booking.result(lecturer,id,new Result(AppointmentStatus.COMPLETED," ",null)));booking.result(lecturer,id,new Result(AppointmentStatus.COMPLETED,"Đã tư vấn","Ôn tập thêm"));error("INVALID_STATE",()->booking.result(lecturer,id,new Result(AppointmentStatus.NO_SHOW,null,null)));assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.BOOKED); }
 @Test void BR_E4_noShowThresholdBlocksAndAdminCanUnblock() { tx.executeWithoutResult(s->students.findById(student).orElseThrow().noShowCount=2);Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);start(sid);booking.result(lecturer,id,new Result(AppointmentStatus.NO_SHOW,null,null));var st=students.findById(student).orElseThrow();assertThat(st.noShowCount).isZero();assertThat(st.bookingBlockedUntil).isEqualTo(now().plusDays(14));error("BOOKING_BLOCKED",()->book(student,slot(lecturer,48)));accounts.unblock(admin,student,true);assertThat(students.findById(student).orElseThrow().bookingBlockedUntil).isNull();assertThat(notices.findAll()).anyMatch(n->n.type.equals("BLOCKED")).anyMatch(n->n.type.equals("UNBLOCKED")); }
 @Test void BR_E5_completedOnlyUniqueAndSevenDayBoundary() { Long sid=slot(lecturer,48),id=book(student,sid);error("NOT_COMPLETED",()->booking.review(student,id,new Review(5,"Tốt")));confirm(id);start(sid);booking.result(lecturer,id,new Result(AppointmentStatus.COMPLETED,"Đã tư vấn",null));error("NOT_OWNER",()->booking.review(student2,id,new Review(5,"Tốt")));clock.set(slots.findById(sid).orElseThrow().endTime.plusDays(7).atZone(clock.getZone()).toInstant());booking.review(student,id,new Review(4,"Hữu ích"));error("ALREADY_REVIEWED",()->booking.review(student,id,new Review(5,"Tốt")));assertThat(feedback.average(lecturer)).isEqualTo(4.0);clock.set(clock.instant().plusSeconds(1));error("FEEDBACK_EXPIRED",()->booking.review(student,id,new Review(5,"Tốt"))); }
 @Test void BR_M1_excelCommitsValidRowsAndReportsInvalidRows() throws Exception {
  byte[] data;try(var w=new XSSFWorkbook();var out=new ByteArrayOutputStream()){var s=w.createSheet();String[][] rows={{"email","fullName","phone","role","code","className","departmentId"},{"import@ptit.edu.vn","Giảng viên mới","0912345678","LECTURER","GVNEW","","1"},{"bad-email","Tên lỗi","123","STUDENT","BAD","",""}};for(int i=0;i<rows.length;i++){var r=s.createRow(i);for(int j=0;j<rows[i].length;j++)r.createCell(j).setCellValue(rows[i][j]);}w.write(out);data=out.toByteArray();}
  var report=imports.upload(admin,new MockMultipartFile("file","accounts.xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",data));assertThat(report.created()).isOne();assertThat(report.errors()).hasSize(1);assertThat(users.findByEmail("import@ptit.edu.vn").orElseThrow().mustChangePassword).isTrue();
 }
 @Test void BR_M2_adminCannotSelfLockAndLockedLecturerIsHidden() { error("SELF_LOCK",()->accounts.status(admin,admin,UserStatus.LOCKED));accounts.status(admin,lecturer,UserStatus.LOCKED);assertThat(profiles.search("",null,null,PageRequest.of(0,10)).content()).noneMatch(l->l.profile().id().equals(lecturer)); }
 @Test void BR_M1_adminCanEditStudentEmailAndCodeAndDuplicatesRollback() {
  assertThat(accounts.create(admin,new Account("optional@ptit.edu.vn","Giảng viên không có SĐT",null,Role.LECTURER,"GVOPTIONAL",null,null)).phone()).isNull();
  accounts.edit(admin,student,new AccountEdit("Tên đã sửa","0997777777","D27",1,"edited@ptit.edu.vn","EDITED01"));assertThat(profiles.me(student).email()).isEqualTo("edited@ptit.edu.vn");assertThat(profiles.me(student).code()).isEqualTo("EDITED01");
  assertThatThrownBy(()->accounts.edit(admin,student2,new AccountEdit("Tên lỗi","0997777777",null,null,null,null))).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);assertThat(profiles.me(student2).fullName()).isNotEqualTo("Tên lỗi");
 }
 @Test void BR_E4_adminCanResetCounterWithoutRemovingBookingBlock() {
  var until=now().plusDays(2);tx.executeWithoutResult(s->{var st=students.findById(student).orElseThrow();st.noShowCount=2;st.bookingBlockedUntil=until;});accounts.resetNoShow(admin,student);var st=students.findById(student).orElseThrow();assertThat(st.noShowCount).isZero();assertThat(st.bookingBlockedUntil).isEqualTo(until);assertThat(notices.findAll()).anyMatch(n->n.type.equals("UNBLOCKED"));
 }
 @Test void BR_M3_departmentInUseCannotDeleteAndUsedFieldIsHidden() { var dep=catalog.department(null,new DepartmentInput("TEST","Khoa thử",null));tx.executeWithoutResult(s->students.findById(student).orElseThrow().departmentId=dep.id());error("DEPARTMENT_IN_USE",()->catalog.deleteDepartment(dep.id()));Long id=book(student,slot(lecturer,48));catalog.deleteField(1);assertThat(catalog.fields(false)).noneMatch(f->f.id().equals(1));assertThat(appointments.findById(id).orElseThrow().fieldId).isEqualTo(1); }
 @ParameterizedTest @ValueSource(strings={"0","-1","x","99999"}) void BR_M4_rejectsInvalidConfiguration(String value) { error("INVALID_CONFIG",()->configs.update(admin,"CANCEL_BEFORE_HOURS",value)); }
 @Test void BR_M4_newConfigDoesNotChangeExistingCancellationPolicy() { Long sid=slot(lecturer,48),id=book(student,sid);configs.update(admin,"CANCEL_BEFORE_HOURS","1");clock.set(slots.findById(sid).orElseThrow().startTime.minusHours(2).atZone(clock.getZone()).toInstant());error("CANCEL_TOO_LATE",()->booking.cancel(actor(student,Role.STUDENT),id,new Cancel("Đổi kế hoạch")));assertThat(configs.restore(appointments.findById(id).orElseThrow().policySnapshot).cancelBeforeHours()).isEqualTo(12); }
 @Test void BR_M5_aggregateRatesAndExcelReflectDatabase() throws Exception { Long sid=slot(lecturer,48),id=book(student,sid);confirm(id);start(sid);booking.result(lecturer,id,new Result(AppointmentStatus.COMPLETED,"Đã tư vấn",null));booking.review(student,id,new Review(5,"Tốt"));Long cancelled=book(student,slot(lecturer,48));booking.cancel(actor(student,Role.STUDENT),cancelled,new Cancel("Đổi kế hoạch"));var r=stats.report("month",null,null,null,null);assertThat(r.summary().total()).isEqualTo(2);assertThat(r.summary().completionRate()).isEqualTo(50);assertThat(r.summary().cancellationRate()).isEqualTo(50);assertThat(r.summary().averageRating()).isEqualTo(5);assertThat(stats.report("month",null,null,null,lecturer).summary().cancellationRate()).isEqualTo(50);assertThat(r.topLecturers().get(0).confirmedOrLater()).isOne();try(var workbook=new XSSFWorkbook(new ByteArrayInputStream(stats.excel(r)))){assertThat(workbook.getSheetAt(0).getRow(1).getCell(1).getNumericCellValue()).isEqualTo(2);} }
 @Test void BR_N1_emailOnlyAfterCommitAndFailureCannotRollbackNotifications() {
  Long sid=slot(lecturer,48);long before=notices.count();try{tx.executeWithoutResult(s->{book(student,sid);throw new IllegalStateException("rollback");});}catch(IllegalStateException ignored){}assertThat(notices.count()).isEqualTo(before);verify(mail,after(200).never()).send(any(SimpleMailMessage.class));
  doThrow(new org.springframework.mail.MailSendException("SMTP unavailable")).when(mail).send(any(SimpleMailMessage.class));book(student,sid);verify(mail,timeout(5000).atLeastOnce()).send(any(SimpleMailMessage.class));assertThat(notices.count()).isEqualTo(before+1);assertThat(appointments.count()).isOne();
 }
 @Test void BR_L1_auditsLoginAppointmentAndConfigurationChangesWithoutSecrets() {
  var u=users.findById(student).orElseThrow();auth.login(new Login(u.email,"Password1"),"127.0.0.1");Long id=book(student,slot(lecturer,48));confirm(id);configs.update(admin,"MAX_ACTIVE_PER_STUDENT","4");assertThat(logs.findAll()).extracting(a->a.action).contains("LOGIN_SUCCESS","APPOINTMENT_PENDING","APPOINTMENT_CONFIRMED","CONFIG_CHANGED");assertThat(logs.findAll()).allMatch(l->l.detail==null||!l.detail.contains("Password1"));
 }
 @Test void RBAC_andOwnershipReturnCorrectHttpStatuses() throws Exception {
  mvc.perform(get("/api/appointments")).andExpect(status().isUnauthorized());mvc.perform(get("/api/admin/users").header("Authorization","Bearer "+token(student))).andExpect(status().isForbidden());Long id=book(student,slot(lecturer,48));mvc.perform(get("/api/appointments/"+id).header("Authorization","Bearer "+token(student2))).andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("NOT_OWNER"));
 }
 @Test void BR_B1_paginatedListHasBoundedQueriesAndCorrectOwnership() {
  for(int i=0;i<3;i++)book(student,slot(lecturer,48+i));
  var statistics=entityManagerFactory.unwrap(org.hibernate.SessionFactory.class).getStatistics();statistics.setStatisticsEnabled(true);statistics.clear();
  try { var result=booking.list(actor(student,Role.STUDENT),null,null,null,PageRequest.of(0,2));assertThat(result.totalElements()).isEqualTo(3);assertThat(result.content()).hasSize(2).allMatch(a->a.studentId().equals(student)&&a.lecturerName()!=null&&a.slot().startTime()!=null);assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2); }
  finally { statistics.setStatisticsEnabled(false); }
 }
 @Test void HTTP_contract_handlesMissingPathsPartsAndDateFilters() throws Exception {
  mvc.perform(get("/api/does-not-exist").header("Authorization","Bearer "+token(student))).andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
  mvc.perform(multipart("/api/appointments/1/attachment").header("Authorization","Bearer "+token(student))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));
  mvc.perform(get("/api/admin/stats").param("from","2026-11-01T00:00:00").param("to","2026-12-01T00:00:00").header("Authorization","Bearer "+token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.summary.total").value(0));
 }
 @Autowired SlotCleanupService cleanup;

 @Test void BR_K1_K2_K6_K7_keepHistoryAndStrictCutoff() {
  var cutoff=now().minusDays(30);
  Long edge=slot(lecturer,cutoff.minusMinutes(30));
  Long old=slot(lecturer2,cutoff.minusMinutes(30).minusSeconds(1));
  Long closed=slot(lecturer,cutoff.minusDays(1));
  slotService.state(lecturer,closed,SlotStatus.CLOSED);
  var keep=new ArrayList<Long>(List.of(edge,slot(lecturer,cutoff.plusDays(1)),slot(lecturer,48)));
  for(var state:List.of("HELD","BOOKED")) {
   Long sid=slot(lecturer,cutoff.minusDays(keep.size()+2));
   jdbc.update("update availability_slots set status=? where id=?",state,sid);
   keep.add(sid);
  }
  for(var status:AppointmentStatus.values()) {
   Long sid=slot(lecturer,cutoff.minusDays(20+status.ordinal()));
   jdbc.update("insert into appointments(code,student_id,lecturer_id,slot_id,topic,mode,status,policy_snapshot) values (?,?,?,?,'Tư vấn','OFFLINE',?,?)",
    "HISTORY"+status.ordinal(),student,lecturer,sid,status.name(),configs.snapshot(configs.policy()));
   keep.add(sid);
  }
  Long topicSlot=slot(lecturer,49);
  var topic=topic(topicSlot,1,3);
  topicService.cancel(lecturer,topic.id(),new Cancel("Đổi lịch"));
  jdbc.update("update availability_slots set start_time=?,end_time=? where id=?",cutoff.minusDays(60),cutoff.minusDays(60).plusMinutes(30),topicSlot);
  keep.add(topicSlot);
  var before=stats.report("month",null,null,null,null);
  var history=appointments.count();
  assertThat(cleanup.cleanupExpired()).isEqualTo(2);
  assertThat(slots.findAllById(List.of(old,closed))).isEmpty();
  assertThat(slots.findAllById(keep)).hasSize(keep.size());
  assertThat(appointments.count()).isEqualTo(history);
  assertThat(stats.report("month",null,null,null,null)).isEqualTo(before);
  assertThat(cleanup.cleanupExpired()).isZero();
  assertThat(logs.findAll().stream().filter(l->l.action.equals("SLOT_CLEANUP")).count()).isOne();
 }
 @Test void BR_K3_bookingCommitSurvivesConcurrentCleanup() throws Exception {
  Long sid=slot(lecturer,48);
  var booked=new CountDownLatch(1);
  var release=new CountDownLatch(1);
  var pool=Executors.newFixedThreadPool(2);
  try {
   var bookingFuture=pool.submit(()->tx.execute(transaction->{
    var id=book(student,sid);
    booked.countDown();
    try { if(!release.await(20,TimeUnit.SECONDS)) throw new IllegalStateException(); }
    catch(InterruptedException ex) { throw new IllegalStateException(ex); }
    return id;
   }));
   assertThat(booked.await(20,TimeUnit.SECONDS)).isTrue();
   timeAt(now().plusDays(40));
   assertThat(slots.cleanupCandidates(now().minusDays(30),0,PageRequest.of(0,200))).contains(sid);
   var cleaning=pool.submit(cleanup::cleanupExpired);
   release.countDown();
   assertThat(cleaning.get(30,TimeUnit.SECONDS)).isZero();
   assertThat(appointments.findById(bookingFuture.get(30,TimeUnit.SECONDS))).isPresent();
   assertThat(slots.existsById(sid)).isTrue();
   Long stale=slot(lecturer,now().minusDays(50));
   assertThat(cleanup.cleanupExpired()).isOne();
   error("SLOT_NOT_AVAILABLE",()->book(student,stale));
  } finally { release.countDown(); pool.shutdownNow(); }
 }
 @Test void BR_K4_batchRollbackContinuesAndNextRunRetries() {
  var rows=new ArrayList<Object[]>();
  for(int i=0;i<450;i++) {
   var start=now().minusDays(60).plusMinutes(i);
   rows.add(new Object[]{lecturer,start,start.plusMinutes(1)});
  }
  jdbc.batchUpdate("insert into availability_slots(lecturer_id,start_time,end_time,mode,status) values (?,?,?,'OFFLINE','OPEN')",rows);
  var references=jdbc.queryForList("select table_name from information_schema.key_column_usage where table_schema=database() and referenced_table_name='availability_slots' and referenced_column_name='id'",String.class);
  assertThat(references).containsExactlyInAnyOrder("appointments","topic_sessions");
  var plan=jdbc.queryForList("explain select s.id from availability_slots s where s.id>0 and s.status in ('OPEN','CLOSED') and s.end_time<? and not exists(select 1 from appointments a where a.slot_id=s.id) and not exists(select 1 from topic_sessions t where t.slot_id=s.id) order by s.id limit 200",now().minusDays(30));
  assertThat(plan.toString()).contains("ix_slots_cleanup");
  Long fail=jdbc.queryForObject("select min(id)+10 from availability_slots",Long.class);
  jdbc.execute("create table cleanup_test_hold(slot_id bigint primary key, foreign key(slot_id) references availability_slots(id))");
  try { jdbc.update("insert into cleanup_test_hold(slot_id) values (?)",fail); assertThat(cleanup.cleanupExpired()).isEqualTo(250); }
  finally { jdbc.execute("drop table cleanup_test_hold"); }
  assertThat(cleanup.cleanupExpired()).isEqualTo(200);
  assertThat(slots.count()).isZero();
 }
 @Test void BR_K5_cleanupConfiguration() throws Exception {
  slot(lecturer,now().minusDays(31));
  try {
   configs.update(admin,"SLOT_CLEANUP_ENABLED","0");
   assertThat(cleanup.cleanupExpired()).isZero();
   assertThat(slots.count()).isOne();
   assertThat(logs.findAll()).noneMatch(l->l.action.equals("SLOT_CLEANUP"));
   for(String key:List.of("SLOT_RETENTION_DAYS","BLOCK_DAYS","GROUP_MAX_MEMBERS"))
    error("INVALID_CONFIG",()->configs.update(admin,key,"0"));
   error("INVALID_CONFIG",()->configs.update(admin,"SLOT_CLEANUP_ENABLED","2"));
   error("INVALID_CONFIG",()->configs.update(admin,"SLOT_RETENTION_DAYS","366"));
   mvc.perform(get("/api/admin/configs").header("Authorization","Bearer "+token(admin))).andExpect(status().isOk())
    .andExpect(jsonPath("$[*].key",org.hamcrest.Matchers.hasItems("SLOT_CLEANUP_ENABLED","SLOT_RETENTION_DAYS")));
  } finally { configs.update(admin,"SLOT_CLEANUP_ENABLED","1"); }
 }
 @Test void BR_K8_lecturerListsPastOnRequestInTwoQueries() throws Exception {
  slot(lecturer,now().minusHours(2));slot(lecturer,48);slot(lecturer,50);
  String auth="Bearer "+token(lecturer);
  mvc.perform(get("/api/lecturer/slots").header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
  mvc.perform(get("/api/lecturer/slots").param("includePast","true").header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3));
  var sql=entityManagerFactory.unwrap(org.hibernate.SessionFactory.class).getStatistics();
  sql.setStatisticsEnabled(true);
  try {
   for(boolean include:List.of(false,true)) {
    sql.clear();
    slotService.mine(lecturer,include,PageRequest.of(0,1));
    assertThat(sql.getPrepareStatementCount()).isLessThanOrEqualTo(2);
   }
  } finally { sql.setStatisticsEnabled(false); }
 }

 @Autowired TopicSessionService topicService;
 @Autowired TopicSessionRepository topicSessions;
 vn.edu.ptithcm.consulting.dto.Views.TopicView topic(Long sid,int min,int max) {
  return topicService.create(lecturer,new TopicCreate(sid,"Hướng dẫn thực tập","Nội dung","thực tập",1,Mode.OFFLINE,null,null,min,max));
 }
 void timeAt(LocalDateTime date) { clock.set(date.atZone(clock.getZone()).toInstant()); }
 @Test void BR_T1_T10_T11_topicOwnershipDiscoveryAndAudit() throws Exception {
  error("NOT_OWNER",()->topic(slot(lecturer2,48),1,3));
  error("INVALID_CAPACITY",()->topic(slot(lecturer,50),4,3));
  var t=topic(slot(lecturer,48),1,3);
  assertThat(slots.findById(t.slotId()).orElseThrow().status).isEqualTo(SlotStatus.BOOKED);
  topicService.register(student,t.id(),new TopicQuestion("Nộp hồ sơ khi nào?"));
  assertThat(topicService.get(student2,t.id()).participants()).isEmpty();
  assertThat(topicService.get(student2,t.id()).registered()).isOne();
  assertThat(topicService.manage(lecturer,t.id()).participants()).singleElement().satisfies(p->assertThat(p.question()).isEqualTo("Nộp hồ sơ khi nào?"));
  assertThat(logs.findAll()).anyMatch(log->log.action.equals("TOPIC_CREATED")).anyMatch(log->log.action.equals("TOPIC_REGISTERED"));
  mvc.perform(get("/api/topics")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/topics").param("q","thực tập").param("onlyAvailable","true").param("from",now().toString()).header("Authorization","Bearer "+token(student)))
   .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(t.id()));
  mvc.perform(get("/api/lecturer/topics/"+t.id()).header("Authorization","Bearer "+token(student))).andExpect(status().isForbidden());
  mvc.perform(get("/api/lecturer/topics/"+t.id()).header("Authorization","Bearer "+token(lecturer2))).andExpect(status().isForbidden());
  mvc.perform(get("/api/lecturer/topics/"+t.id()).header("Authorization","Bearer "+token(admin))).andExpect(status().isOk());
  mvc.perform(get("/api/topics/999999999").header("Authorization","Bearer "+token(student))).andExpect(status().isNotFound());
 }
 @Test void BR_T2_checksOtherAppointmentsAndBookingLimitInBothDirections() {
  var t=topic(slot(lecturer,48),1,3);
  Long overlapping=slot(lecturer2,48);
  book(student,overlapping);
  error("TIME_CONFLICT",()->topicService.register(student,t.id(),new TopicQuestion(null)));
  topicService.register(student2,t.id(),new TopicQuestion(null));
  error("SLOT_NOT_AVAILABLE",()->book(student2,t.slotId()));
  Long otherOverlap=slot(user(Role.LECTURER),48);
  error("TIME_CONFLICT",()->book(student2,otherOverlap));
  configs.update(admin,"MAX_ACTIVE_PER_STUDENT","1");
  error("MAX_ACTIVE_EXCEEDED",()->book(student2,slot(lecturer2,52)));
 }
 @ParameterizedTest @ValueSource(booleans={false,true})
 void BR_T2_simultaneousTopicAndBookingRespectStudentLimitAndTimeConflict(boolean overlap) throws Exception {
  if(!overlap) configs.update(admin,"MAX_ACTIVE_PER_STUDENT","1");
  var t=topic(slot(lecturer,48),1,3);
  Long other=slot(lecturer2,overlap?48:52);
  var ready=new CountDownLatch(2);
  var pool=Executors.newFixedThreadPool(2);
  try {
   var results=pool.invokeAll(List.<Callable<String>>of(
    ()->{ready.countDown();ready.await();return outcome(()->topicService.register(student,t.id(),new TopicQuestion(null)));},
    ()->{ready.countDown();ready.await();return outcome(()->book(student,other));}
   ));
   assertThat(List.of(results.get(0).get(),results.get(1).get())).containsExactlyInAnyOrder("OK",overlap?"TIME_CONFLICT":"MAX_ACTIVE_EXCEEDED");
  } finally { pool.shutdownNow(); }
 }
 private String outcome(Runnable call) {
  try { call.run(); return "OK"; } catch(BusinessException e) { return e.errorCode; }
 }
 @Test void BR_T3_tenStudentsCompeteForThreePlaces() throws Exception {
  var t=topic(slot(lecturer,48),1,3);
  var ids=new ArrayList<Long>();
  for(int i=0;i<10;i++) ids.add(user(Role.STUDENT));
  var ready=new CountDownLatch(ids.size());
  var pool=Executors.newFixedThreadPool(ids.size());
  try {
   var results=pool.invokeAll(ids.stream().<Callable<String>>map(id->()->{
    ready.countDown();ready.await();return outcome(()->topicService.register(id,t.id(),new TopicQuestion(null)));
   }).toList());
   var outcomes=new ArrayList<String>();
   for(var result:results) outcomes.add(result.get());
   assertThat(outcomes.stream().filter("OK"::equals).count()).isEqualTo(3);
   assertThat(outcomes.stream().filter("TOPIC_FULL"::equals).count()).isEqualTo(7);
  } finally { pool.shutdownNow(); }
  assertThat(topicService.get(student,t.id()).status()).isEqualTo(TopicSession.Status.FULL);
  var accepted=topicService.manage(lecturer,t.id()).participants().get(0);
  topicService.unregister(accepted.studentId(),t.id());
  assertThat(topicService.get(student,t.id()).status()).isEqualTo(TopicSession.Status.OPEN);
 }
 @Test void BR_T4_T5_deadlinesUseExactBoundaryAndSchedulerCancelsOnce() {
  var t=topic(slot(lecturer,48),2,3);
  timeAt(t.registrationDeadline());
  topicService.register(student,t.id(),new TopicQuestion(null));
  timeAt(t.registrationDeadline().plusSeconds(1));
  error("REGISTRATION_CLOSED",()->topicService.register(student2,t.id(),new TopicQuestion(null)));
  topicService.advance(t.id());
  long count=notices.count();
  topicService.advance(t.id());
  assertThat(notices.count()).isEqualTo(count);
  assertThat(topicService.get(student,t.id()).status()).isEqualTo(TopicSession.Status.CANCELLED);
  assertThat(slots.findById(t.slotId()).orElseThrow().status).isEqualTo(SlotStatus.OPEN);
 }
 @Test void BR_T4_T6_cancelBoundaryAndLecturerLock() {
  var first=topic(slot(lecturer,48),1,3);
  var second=topic(slot(lecturer,50),1,3);
  topicService.register(student,first.id(),new TopicQuestion(null));
  topicService.register(student2,first.id(),new TopicQuestion(null));
  timeAt(first.startTime().minusHours(12));
  topicService.unregister(student,first.id());
  timeAt(first.startTime().minusHours(12).plusSeconds(1));
  error("CANCEL_TOO_LATE",()->topicService.unregister(student2,first.id()));
  error("CANCEL_TOO_LATE",()->topicService.cancel(lecturer,first.id(),new Cancel("Đổi kế hoạch")));
  topicService.cancel(lecturer,second.id(),new Cancel("Đổi kế hoạch"));
  accounts.status(admin,lecturer,UserStatus.LOCKED);
  assertThat(topicService.get(student2,first.id()).status()).isEqualTo(TopicSession.Status.CANCELLED);
  assertThat(slots.findById(first.slotId()).orElseThrow().status).isEqualTo(SlotStatus.CLOSED);
 }
 @Test void BR_T7_T8_T9_remindersAttendanceNoShowAndReview() {
  var t=topic(slot(lecturer,48),1,3);
  topicService.register(student,t.id(),new TopicQuestion(null));
  topicService.register(student2,t.id(),new TopicQuestion(null));
  jdbc.update("update students set no_show_count=2 where user_id=?",student2);
  timeAt(t.startTime().minusHours(24));
  topicService.advance(t.id());
  topicService.advance(t.id());
  assertThat(notices.findAll().stream().filter(n->n.type.equals("TOPIC_REMINDER")).count()).isEqualTo(3);
  timeAt(t.startTime().minusHours(1));
  topicService.advance(t.id());
  topicService.advance(t.id());
  assertThat(notices.findAll().stream().filter(n->n.type.equals("TOPIC_REMINDER")).count()).isEqualTo(6);
  start(t.slotId());
  topicService.advance(t.id());
  assertThat(topicService.get(student,t.id()).status()).isEqualTo(TopicSession.Status.IN_PROGRESS);
  var result=new TopicResult("Giải đáp câu hỏi",null,List.of(
   new TopicAttendance(student,TopicRegistration.Status.ATTENDED),new TopicAttendance(student2,TopicRegistration.Status.NO_SHOW)));
  topicService.result(lecturer,t.id(),result);
  error("INVALID_STATE",()->topicService.result(lecturer,t.id(),result));
  assertThat(students.findById(student2).orElseThrow().bookingBlockedUntil).isEqualTo(now().plusDays(14));
  error("NOT_ATTENDED",()->topicService.review(student2,t.id(),new Review(4,"Tốt")));
  timeAt(t.endTime().plusDays(7));
  assertThat(topicService.review(student,t.id(),new Review(4,"Tốt")).rating()).isEqualTo(4);
  error("ALREADY_REVIEWED",()->topicService.review(student,t.id(),new Review(4,"Tốt")));
  timeAt(t.endTime().plusDays(7).plusSeconds(1));
  error("FEEDBACK_EXPIRED",()->topicService.review(student,t.id(),new Review(4,"Tốt")));
 }

 Long group(Long leader,Long sid,Long... invited) {
  var codes=Arrays.stream(invited).map(id->students.findById(id).orElseThrow().studentCode).toList();
  return booking.book(leader,new Book(sid,1,"Hướng dẫn đồ án",null,Mode.OFFLINE,codes)).id();
 }
 @Test void BR_N1_N2_N3_invitationDeadlineResponsesAndCancellation() {
  long sid=slot(lecturer,48);
  String own=students.findById(student).orElseThrow().studentCode;
  error("INVALID_MEMBER_CODES",()->booking.book(student,new Book(sid,1,"Đồ án",null,Mode.OFFLINE,List.of(own))));
  String other=students.findById(student2).orElseThrow().studentCode;
  error("INVALID_MEMBER_CODES",()->booking.book(student,new Book(sid,1,"Đồ án",null,Mode.OFFLINE,List.of(other,other))));
  Long third=user(Role.STUDENT);
  long id=group(student,sid,student2,third);
  confirm(id);
  var deadline=booking.get(actor(student2,Role.STUDENT),id).invitationDeadline();
  timeAt(deadline);
  booking.groupResponse(student2,id,new GroupResponse("ACCEPT"));
  booking.groupResponse(third,id,new GroupResponse("DECLINE"));
  assertThat(appointments.activeCount(student2)).isOne();
  assertThat(appointments.activeCount(third)).isZero();
  booking.groupResponse(student2,id,new GroupResponse("WITHDRAW"));
  assertThat(appointments.activeCount(student2)).isZero();
  assertThat(appointments.findById(id).orElseThrow().status).isEqualTo(AppointmentStatus.CONFIRMED);
  booking.cancel(actor(student,Role.STUDENT),id,new Cancel("Nhóm đổi kế hoạch"));
  assertThat(slots.findById(sid).orElseThrow().status).isEqualTo(SlotStatus.OPEN);
  assertThat(notices.findAll()).anyMatch(n->n.type.equals("GROUP_INVITED"));
 }
 @Test void BR_N4_N5_groupAccessFilesResultAndLeaderReview() throws Exception {
  long sid=slot(lecturer,48),id=group(student,sid,student2);
  assertThat(booking.get(actor(student2,Role.STUDENT),id).members()).hasSize(2);
  Long outsider=user(Role.STUDENT);
  error("NOT_OWNER",()->booking.get(actor(outsider,Role.STUDENT),id));
  files.upload(actor(student,Role.STUDENT),id,new MockMultipartFile("file","a.pdf","application/pdf","%PDF-1.7".getBytes()));
  error("NOT_OWNER",()->files.download(actor(student2,Role.STUDENT),id));
  booking.groupResponse(student2,id,new GroupResponse("ACCEPT"));
  assertThat(files.download(actor(student2,Role.STUDENT),id).mime()).isEqualTo("application/pdf");
  error("NOT_OWNER",()->booking.cancel(actor(student2,Role.STUDENT),id,new Cancel("Từ chối")));
  confirm(id);
  start(sid);
  booking.result(lecturer,id,new Result(AppointmentStatus.COMPLETED,"Đã hướng dẫn",null));
  assertThat(booking.get(actor(student2,Role.STUDENT),id).resultNote()).isEqualTo("Đã hướng dẫn");
  error("NOT_OWNER",()->booking.review(student2,id,new Review(4,"Tốt")));
  assertThat(booking.review(student,id,new Review(4,"Tốt")).rating()).isEqualTo(4);
 }
 @Test void BR_N4_groupNoShowAppliesOnlyToLeader() {
  long sid=slot(lecturer,48),id=group(student,sid,student2);
  booking.groupResponse(student2,id,new GroupResponse("ACCEPT"));
  confirm(id); start(sid);
  booking.result(lecturer,id,new Result(AppointmentStatus.NO_SHOW,null,null));
  assertThat(students.findById(student).orElseThrow().noShowCount).isOne();
  assertThat(students.findById(student2).orElseThrow().noShowCount).isZero();
 }
 @Test void BR_N6_twoConcurrentAcceptancesAtSameTimeHaveOneWinner() throws Exception {
  Long otherLeader=user(Role.STUDENT);
  long one=group(student,slot(lecturer,48),student2);
  long two=group(otherLeader,slot(lecturer2,48),student2);
  var ready=new CountDownLatch(2);
  var pool=Executors.newFixedThreadPool(2);
  try {
   var requests=pool.invokeAll(List.<Callable<String>>of(
    ()->{ready.countDown();ready.await();return outcome(()->booking.groupResponse(student2,one,new GroupResponse("ACCEPT")));},
    ()->{ready.countDown();ready.await();return outcome(()->booking.groupResponse(student2,two,new GroupResponse("ACCEPT")));}
   ));
   assertThat(List.of(requests.get(0).get(),requests.get(1).get())).containsExactlyInAnyOrder("OK","TIME_CONFLICT");
  } finally { pool.shutdownNow(); }
  assertThat(appointments.activeCount(student2)).isOne();
 }

 @Autowired vn.edu.ptithcm.consulting.config.DemoDataSeeder seeder;
 @Autowired org.springframework.core.env.ConfigurableEnvironment environment;
 @Test void demoSeederCanBeDisabledRejectsProdAndIsIdempotent() throws Exception {
  var counts=demoCounts();
  seeder.run();
  assertThat(demoCounts()).isEqualTo(counts);
  var source=new org.springframework.core.env.MapPropertySource("demo-test",Map.of("app.demo-data",true,"app.demo-password","DemoConnect2026"));
  environment.getPropertySources().addFirst(source);
  var profiles=environment.getActiveProfiles();
  try {
   environment.setActiveProfiles("prod");
   assertThatThrownBy(()->seeder.run()).isInstanceOf(IllegalStateException.class).hasMessageContaining("prod");
   assertThat(demoCounts()).isEqualTo(counts);
   environment.setActiveProfiles(profiles);
   seeder.run();
   var populated=demoCounts();
   assertThat(populated.get("users")-counts.get("users")).isEqualTo(43);
   assertThat(populated.get("topic_sessions")).isEqualTo(8);
   assertThat(populated.get("appointment_members")).isGreaterThanOrEqualTo(10);
   assertThat(populated.get("feedbacks")+populated.get("topic_feedbacks")).isBetween(30L,50L);
   seeder.run();
   assertThat(demoCounts()).isEqualTo(populated);
   var demo=users.findByEmail("student.demo@ptit.demo").orElseThrow();
   assertThat(demo.mustChangePassword).isFalse();
   assertThat(encoder.matches("DemoConnect2026",demo.passwordHash)).isTrue();
   mvc.perform(get("/api/topics").header("Authorization","Bearer "+token(demo.id)))
    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(6));
   mvc.perform(get("/api/appointments/group-invitations").header("Authorization","Bearer "+token(demo.id)))
    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
   mvc.perform(get("/api/admin/stats").header("Authorization","Bearer "+token(admin)))
    .andExpect(status().isOk()).andExpect(jsonPath("$.topics.sessions").value(7));
  } finally {
   environment.setActiveProfiles(profiles);
   environment.getPropertySources().remove(source.getName());
  }
 }
 private Map<String,Long> demoCounts() {
  var result=new LinkedHashMap<String,Long>();
  for(String table:List.of("users","availability_slots","appointments","appointment_members","feedbacks","topic_sessions","topic_registrations","topic_feedbacks","notifications","activity_logs"))
   result.put(table,jdbc.queryForObject("select count(*) from "+table,Long.class));
  return result;
 }

 @Test void migrationsPreserveExistingV2BookingAndSlotConstraint() throws Exception {
  String user=MYSQL.getUsername();
  var prepare=MYSQL.execInContainer("mysql","-uroot","-p"+MYSQL.getPassword(),"-e",
   "CREATE DATABASE migration_check CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; GRANT ALL ON migration_check.* TO '"+user+"'@'%';");
  assertThat(prepare.getExitCode()).isZero();
  String url=MYSQL.getJdbcUrl().replace("/consulting_booking","/migration_check");
  var builder=org.flywaydb.core.Flyway.configure().dataSource(url,user,MYSQL.getPassword());
  builder.target("2").load().migrate();
  var old=new JdbcTemplate(new org.springframework.jdbc.datasource.DriverManagerDataSource(url,user,MYSQL.getPassword()));
  old.update("insert into users(id,email,password_hash,full_name,role) values (1,'old@student.test','test','Sinh viên','STUDENT'),(2,'old@teacher.test','test','Giảng viên','LECTURER')");
  old.update("insert into students(user_id,student_code) values (1,'OLD-SV')");
  old.update("insert into lecturers(user_id,lecturer_code) values (2,'OLD-GV')");
  old.update("insert into availability_slots(id,lecturer_id,start_time,end_time,mode,status) values (1,2,'2026-11-18 08:00:00','2026-11-18 08:30:00','OFFLINE','HELD')");
  String snapshot="{\"maxActive\":3,\"minBookHours\":24,\"maxBookDays\":30,\"slotMinutes\":30,\"cancelBeforeHours\":12,\"respondHours\":24,\"noShowLimit\":3,\"blockDays\":14}";
  old.update("insert into appointments(code,student_id,lecturer_id,slot_id,topic,mode,policy_snapshot) values ('LH-OLD',1,2,1,'Lịch cũ','OFFLINE',?)",snapshot);
  org.flywaydb.core.Flyway.configure().dataSource(url,user,MYSQL.getPassword()).load().migrate();
  assertThat(old.queryForObject("select is_group from appointments where code='LH-OLD'",Boolean.class)).isFalse();
  assertThat(configs.restore(old.queryForObject("select policy_snapshot from appointments where code='LH-OLD'",String.class)).groupMaxMembers()).isEqualTo(6);
  assertThat(old.queryForObject("select config_value from system_configs where config_key='TOPIC_MAX_PARTICIPANTS'",String.class)).isEqualTo("30");
  assertThatThrownBy(()->old.update("insert into appointments(code,student_id,lecturer_id,slot_id,topic,mode,policy_snapshot) values ('LH-DUP',1,2,1,'Trùng lịch','OFFLINE',?)",snapshot))
   .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
 }

 @Test void topicAndGroupRoutesEnforceRoleAndMissingIds() throws Exception {
  var getPaths=Map.of(
   "/api/topics",student,"/api/topics/mine",student,"/api/topics/99999999",student,
   "/api/lecturer/topics",lecturer,"/api/lecturer/topics/99999999",lecturer,"/api/admin/topics",admin,
   "/api/appointments/group-invitations",student,"/api/appointments/group-candidates?q=SV",student);
  for(var route:getPaths.entrySet()) {
   mvc.perform(get(route.getKey())).andExpect(status().isUnauthorized());
   Long wrong=route.getValue().equals(student)?lecturer:student;
   mvc.perform(get(route.getKey()).header("Authorization","Bearer "+token(wrong))).andExpect(status().isForbidden());
   mvc.perform(get(route.getKey()).header("Authorization","Bearer "+token(route.getValue())))
    .andExpect(route.getKey().endsWith("/99999999")?status().isNotFound():status().isOk());
  }
  var posts=Map.of(
   "/api/topics/99999999/register","{}",
   "/api/topics/99999999/unregister","{}",
   "/api/topics/99999999/feedback","{\"rating\":5}",
   "/api/lecturer/topics","{\"slotId\":99999999,\"topic\":\"Tư vấn\",\"mode\":\"OFFLINE\",\"minParticipants\":1,\"maxParticipants\":3}",
   "/api/lecturer/topics/99999999/cancel","{\"reason\":\"Đổi lịch\"}",
   "/api/lecturer/topics/99999999/result","{\"resultNote\":\"Kết quả\",\"attendance\":[]}",
   "/api/appointments/99999999/group-response","{\"action\":\"ACCEPT\"}");
  for(var route:posts.entrySet()) {
   var base=post(route.getKey()).contentType("application/json").content(route.getValue());
   mvc.perform(base).andExpect(status().isUnauthorized());
   boolean forLecturer=route.getKey().startsWith("/api/lecturer/");
   mvc.perform(post(route.getKey()).contentType("application/json").content(route.getValue())
    .header("Authorization","Bearer "+token(forLecturer?student:lecturer))).andExpect(status().isForbidden());
   mvc.perform(post(route.getKey()).contentType("application/json").content(route.getValue())
    .header("Authorization","Bearer "+token(forLecturer?lecturer:student))).andExpect(status().isNotFound());
  }
 }
}
