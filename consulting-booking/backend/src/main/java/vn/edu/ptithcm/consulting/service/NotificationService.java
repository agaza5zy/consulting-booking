package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import vn.edu.ptithcm.consulting.entity.Notification;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.util.Time;
import vn.edu.ptithcm.consulting.exception.BusinessException;
@Service @RequiredArgsConstructor
public class NotificationService {
 public record Mail(String to,String subject,String text) {}
 private final NotificationRepository notifications; private final UserRepository users; private final ApplicationEventPublisher events; private final Time time;
 public void send(Long user,Long appointment,String type,String title,String content) {
  send(user,appointment,null,type,title,content);
 }
 public void sendTopic(Long user,Long topic,String type,String title,String content) {
  send(user,null,topic,type,title,content);
 }
 private void send(Long user,Long appointment,Long topic,String type,String title,String content) {
  var n=new Notification(); n.topicSessionId=topic; n.userId=user; n.appointmentId=appointment; n.type=type; n.title=title; n.content=content; n.createdAt=time.now(); notifications.save(n);
  events.publishEvent(new Mail(users.findById(user).orElseThrow().email,title,content));
 }
 public void email(String email,String title,String text) { events.publishEvent(new Mail(email,title,text)); }
 @Transactional(readOnly=true) public PageResult<NotificationView> list(Long user,Pageable page) { return PageResult.of(notifications.findByUserId(user,page).map(n->new NotificationView(n.id,n.appointmentId,n.topicSessionId,n.type,n.title,n.content,n.read,n.createdAt))); }
 @Transactional public void read(Long user,Long id) { var n=notifications.findById(id).orElseThrow(BusinessException::missing); if(!n.userId.equals(user)) throw BusinessException.forbidden("NOT_OWNER","Thông báo không thuộc về bạn"); n.read=true; }
 public long unread(Long user) { return notifications.countByUserIdAndReadFalse(user); }
}
