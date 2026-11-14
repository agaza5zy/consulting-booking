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
@SpringBootTest(properties={"app.jwt-secret=test-secret-at-least-thirty-two-bytes-long","app.scheduling-enabled=false","app.bootstrap-email=","app.bootstrap-password="})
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
  for(String t:List.of("feedbacks","notifications","appointments","availability_slots","lecturer_fields","students","lecturers","users","activity_logs")) jdbc.update("delete from "+t);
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
}
