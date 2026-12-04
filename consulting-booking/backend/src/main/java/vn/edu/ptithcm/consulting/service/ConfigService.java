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
 public static final Map<String,Integer> LIMITS=Map.ofEntries(
  Map.entry("MAX_ACTIVE_PER_STUDENT",100), Map.entry("MIN_BOOK_HOURS",720),
  Map.entry("MAX_BOOK_DAYS",365), Map.entry("SLOT_MINUTES",240),
  Map.entry("CANCEL_BEFORE_HOURS",720), Map.entry("RESPOND_HOURS",720),
  Map.entry("NO_SHOW_LIMIT",100), Map.entry("BLOCK_DAYS",365),
  Map.entry("TOPIC_REGISTER_BEFORE_HOURS",720), Map.entry("TOPIC_CANCEL_BEFORE_HOURS",720),
  Map.entry("TOPIC_MAX_PARTICIPANTS",200), Map.entry("GROUP_MAX_MEMBERS",20));
 private static final Map<String,Integer> MINIMUMS=Map.of("TOPIC_MAX_PARTICIPANTS",2,"GROUP_MAX_MEMBERS",2);
 private static final Map<String,Integer> SNAPSHOT_DEFAULTS=Map.of(
  "topicRegisterBeforeHours",24,"topicCancelBeforeHours",12,"topicMaxParticipants",30,"groupMaxMembers",6);
 private final SystemConfigRepository configs; private final AuditService audit; private final ObjectMapper json;
 public record Policy(int maxActive,int minBookHours,int maxBookDays,int slotMinutes,int cancelBeforeHours,int respondHours,int noShowLimit,int blockDays, int topicRegisterBeforeHours, int topicCancelBeforeHours, int topicMaxParticipants, int groupMaxMembers) {}
 public int get(String key) { return Integer.parseInt(configs.findById(key).orElseThrow(BusinessException::missing).configValue); }
 public Policy policy() { return new Policy(get("MAX_ACTIVE_PER_STUDENT"),get("MIN_BOOK_HOURS"),get("MAX_BOOK_DAYS"),get("SLOT_MINUTES"),get("CANCEL_BEFORE_HOURS"),get("RESPOND_HOURS"),get("NO_SHOW_LIMIT"),get("BLOCK_DAYS"),get("TOPIC_REGISTER_BEFORE_HOURS"),get("TOPIC_CANCEL_BEFORE_HOURS"),get("TOPIC_MAX_PARTICIPANTS"),get("GROUP_MAX_MEMBERS")); }
 public String snapshot(Policy p) { try { return json.writeValueAsString(p); } catch(Exception e) { throw new IllegalStateException(e); } }
 public Policy restore(String text) {
  try {
   var value=(com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(text);
   SNAPSHOT_DEFAULTS.forEach((key, fallback) -> {
    if(!value.has(key)) value.put(key,fallback);
   });
   return json.treeToValue(value,Policy.class);
  } catch(Exception e) { throw new IllegalStateException("Bản chụp quy định không hợp lệ",e); }
 }
 @Transactional(readOnly=true) public List<ConfigView> list() { return configs.findAllById(LIMITS.keySet()).stream().map(c->new ConfigView(c.configKey,c.configValue,c.description)).toList(); }
 @Transactional public void update(Long actor,String key,String value) {
  if(!LIMITS.containsKey(key)) throw BusinessException.missing();
  int n; try { n=Integer.parseInt(value); } catch(NumberFormatException e) { throw BusinessException.bad("INVALID_CONFIG","Cấu hình phải là số nguyên dương"); }
  int lower=MINIMUMS.getOrDefault(key,1); if(n<lower||n>LIMITS.get(key)) throw BusinessException.bad("INVALID_CONFIG","Giá trị phải trong khoảng "+lower+"–"+LIMITS.get(key));
  // Serialize configuration writers and keep a consistent booking window.
  var all=configs.findAllById(LIMITS.keySet());
  var ordered=all.stream().sorted(Comparator.comparing(c->c.configKey)).map(c->configs.lock(c.configKey).orElseThrow()).toList();
  int min=key.equals("MIN_BOOK_HOURS")?n:get("MIN_BOOK_HOURS"); int max=key.equals("MAX_BOOK_DAYS")?n:get("MAX_BOOK_DAYS");
  if(min>max*24) throw BusinessException.bad("INVALID_CONFIG","Thời gian đặt tối thiểu phải nằm trong giới hạn ngày đặt trước");
  var c=ordered.stream().filter(x->x.configKey.equals(key)).findFirst().orElseThrow(); c.configValue=Integer.toString(n);
  audit.log(actor,"CONFIG_CHANGED","CONFIG",key,"Giá trị mới: "+n);
 }
 @Transactional public String nextCode(int year) {
  return nextCode(year,"LH");
 }
 @Transactional public String nextCode(int year,String prefix) {
  String key=(prefix.equals("LH")?"SEQ_":"SEQ_"+prefix+"_")+year; configs.ensureSequence(key); var c=configs.lock(key).orElseThrow(); long n=Long.parseLong(c.configValue)+1;
  c.configValue=Long.toString(n); return prefix+year+String.format("%04d",n);
 }
}
