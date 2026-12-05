package vn.edu.ptithcm.consulting.scheduler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import vn.edu.ptithcm.consulting.repository.AppointmentRepository;
import vn.edu.ptithcm.consulting.service.AppointmentService;
@Component @EnableScheduling @RequiredArgsConstructor @Slf4j
@ConditionalOnProperty(name="app.scheduling-enabled",havingValue="true",matchIfMissing=true)
public class AppointmentJobs {
 private final AppointmentRepository appointments; private final AppointmentService service;
 private final vn.edu.ptithcm.consulting.service.SlotCleanupService cleanup;
 @Scheduled(cron="0 30 2 * * *",zone="Asia/Ho_Chi_Minh") public void cleanupSlots() {
  try { cleanup.cleanupExpired(); }
  catch(Exception ex) { log.warn("Dọn lịch rảnh quá hạn thất bại",ex); }
 }
 @Scheduled(cron="0 */5 * * * *",zone="Asia/Ho_Chi_Minh") public void expire() { for(Long id:appointments.scheduledIds()) try { service.expire(id); } catch(Exception e) { log.warn("Hết hạn lịch {} thất bại: {}",id,e.getClass().getSimpleName()); } }
 @Scheduled(cron="0 * * * * *",zone="Asia/Ho_Chi_Minh") public void remind() { for(Long id:appointments.scheduledIds()) try { service.advanceAndRemind(id); } catch(Exception e) { log.warn("Nhắc lịch {} thất bại: {}",id,e.getClass().getSimpleName()); } }
}
