package vn.edu.ptithcm.consulting.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.ptithcm.consulting.entity.SlotStatus;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.util.Time;

@Service @RequiredArgsConstructor @Slf4j
public class SlotCleanupService {
 private final AvailabilitySlotRepository slots;
 private final AppointmentRepository appointments;
 private final TopicSessionRepository topics;
 private final ConfigService configs;
 private final PlatformTransactionManager transactions;
 private final AuditService audit;
 private final Time time;

 public int cleanupExpired() {
  if(configs.get("SLOT_CLEANUP_ENABLED")==0) return 0;
  var cutoff=time.now().minusDays(configs.get("SLOT_RETENTION_DAYS"));
  var batch=new TransactionTemplate(transactions);
  batch.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  batch.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
  long cursor=0;
  int total=0;
  while(true) {
   var ids=slots.cleanupCandidates(cutoff,cursor,PageRequest.of(0,200));
   if(ids.isEmpty()) break;
   cursor=ids.get(ids.size()-1);
   try {
    total+=batch.execute(status->deleteUnreferenced(ids,cutoff));
   } catch(RuntimeException ex) {
    log.warn("Dọn lô khung giờ đến mã {} thất bại",cursor,ex);
   }
  }
  if(total>0) audit.log(null,"SLOT_CLEANUP","AVAILABILITY_SLOT",null,"Đã xóa "+total+" khung giờ trống kết thúc trước "+cutoff);
  return total;
 }

 private int deleteUnreferenced(List<Long> ids,LocalDateTime cutoff) {
  int deleted=0;
  for(Long id:ids) {
   var slot=slots.lock(id).orElse(null);
   if(slot==null || !slot.endTime.isBefore(cutoff)) continue;
   if(slot.status!=SlotStatus.OPEN && slot.status!=SlotStatus.CLOSED) continue;
   if(appointments.existsBySlotId(id) || topics.existsBySlotId(id)) continue;
   slots.delete(slot);
   deleted++;
  }
  return deleted;
 }
}
