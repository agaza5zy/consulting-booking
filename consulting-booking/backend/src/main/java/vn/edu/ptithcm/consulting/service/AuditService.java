package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.edu.ptithcm.consulting.entity.ActivityLog;
import vn.edu.ptithcm.consulting.repository.ActivityLogRepository;
import vn.edu.ptithcm.consulting.util.Time;
@Service @RequiredArgsConstructor
public class AuditService {
 private final ActivityLogRepository logs; private final Time time;
 public void log(Long user,String action,String type,Object id,String detail) { log(user,action,type,id,detail,null); }
 public void log(Long user,String action,String type,Object id,String detail,String ip) {
  var a=new ActivityLog(); a.userId=user; a.action=action; a.entityType=type; a.entityId=id==null?null:id.toString(); a.detail=detail; a.ipAddress=ip; a.createdAt=time.now(); logs.save(a);
 }
}
