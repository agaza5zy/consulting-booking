package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import vn.edu.ptithcm.consulting.repository.SystemConfigRepository;
import vn.edu.ptithcm.consulting.dto.Views.ConfigView;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import java.util.*;
@Service @RequiredArgsConstructor
public class ConfigService {
 public static final Map<String,Integer> LIMITS=Map.of("MAX_ACTIVE_PER_STUDENT",100,"MIN_BOOK_HOURS",720,"MAX_BOOK_DAYS",365,"SLOT_MINUTES",240,"CANCEL_BEFORE_HOURS",720,"RESPOND_HOURS",720,"NO_SHOW_LIMIT",100,"BLOCK_DAYS",365);
 private final SystemConfigRepository configs; private final AuditService audit; private final ObjectMapper json;
 public record Policy(int maxActive,int minBookHours,int maxBookDays,int slotMinutes,int cancelBeforeHours,int respondHours,int noShowLimit,int blockDays) {}
 public int get(String key) { return Integer.parseInt(configs.findById(key).orElseThrow(BusinessException::missing).configValue); }
 public Policy policy() { return new Policy(get("MAX_ACTIVE_PER_STUDENT"),get("MIN_BOOK_HOURS"),get("MAX_BOOK_DAYS"),get("SLOT_MINUTES"),get("CANCEL_BEFORE_HOURS"),get("RESPOND_HOURS"),get("NO_SHOW_LIMIT"),get("BLOCK_DAYS")); }
 public String snapshot(Policy p) { try { return json.writeValueAsString(p); } catch(Exception e) { throw new IllegalStateException(e); } }
 public Policy restore(String text) { try { return json.readValue(text,Policy.class); } catch(Exception e) { throw new IllegalStateException("Bản chụp quy định không hợp lệ",e); } }
 @Transactional(readOnly=true) public List<ConfigView> list() { return configs.findAllById(LIMITS.keySet()).stream().map(c->new ConfigView(c.configKey,c.configValue,c.description)).toList(); }
 @Transactional public void update(Long actor,String key,String value) {
  if(!LIMITS.containsKey(key)) throw BusinessException.missing();
  int n; try { n=Integer.parseInt(value); } catch(NumberFormatException e) { throw BusinessException.bad("INVALID_CONFIG","Cấu hình phải là số nguyên dương"); }
  if(n<1||n>LIMITS.get(key)) throw BusinessException.bad("INVALID_CONFIG","Giá trị phải trong khoảng 1–"+LIMITS.get(key));
  // Serialize configuration writers and keep a consistent booking window.
  var all=configs.findAllById(LIMITS.keySet());
  var ordered=all.stream().sorted(Comparator.comparing(c->c.configKey)).map(c->configs.lock(c.configKey).orElseThrow()).toList();
  int min=key.equals("MIN_BOOK_HOURS")?n:get("MIN_BOOK_HOURS"); int max=key.equals("MAX_BOOK_DAYS")?n:get("MAX_BOOK_DAYS");
  if(min>max*24) throw BusinessException.bad("INVALID_CONFIG","Thời gian đặt tối thiểu phải nằm trong giới hạn ngày đặt trước");
  var c=ordered.stream().filter(x->x.configKey.equals(key)).findFirst().orElseThrow(); c.configValue=Integer.toString(n);
  audit.log(actor,"CONFIG_CHANGED","CONFIG",key,"Giá trị mới: "+n);
 }
 @Transactional public String nextCode(int year) {
  String key="SEQ_"+year; configs.ensureSequence(key); var c=configs.lock(key).orElseThrow(); long n=Long.parseLong(c.configValue)+1;
  c.configValue=Long.toString(n); return "LH"+year+String.format("%04d",n);
 }
}
