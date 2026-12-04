package vn.edu.ptithcm.consulting.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.ptithcm.consulting.repository.TopicSessionRepository;
import vn.edu.ptithcm.consulting.service.TopicSessionService;

@Component @RequiredArgsConstructor @Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.scheduling-enabled",havingValue="true",matchIfMissing=true)
public class TopicJobs {
 private final TopicSessionRepository topics;
 private final TopicSessionService service;

 @Scheduled(cron="0 * * * * *",zone="Asia/Ho_Chi_Minh")
 public void advance() {
  for(Long id:topics.scheduledIds()) {
   try { service.advance(id); }
   catch(Exception e) { log.warn("Xử lý buổi tư vấn theo chủ đề {} thất bại: {}",id,e.getClass().getSimpleName()); }
  }
 }
}
