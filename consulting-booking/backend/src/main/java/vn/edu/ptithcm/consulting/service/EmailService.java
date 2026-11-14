package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.*;
@Service @RequiredArgsConstructor @Slf4j
public class EmailService {
 private final JavaMailSender sender;
 @Value("${app.mail-from}") private String from;
 @Async("mailExecutor") @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void deliver(NotificationService.Mail event) {
  try { var m=new SimpleMailMessage(); m.setFrom(from); m.setTo(event.to()); m.setSubject(event.subject()); m.setText(event.text()); sender.send(m); }
  catch(Exception e) { log.warn("Không gửi được email: {}",e.getClass().getSimpleName()); }
 }
}
