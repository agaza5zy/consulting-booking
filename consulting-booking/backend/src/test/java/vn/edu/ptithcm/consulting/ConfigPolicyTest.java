package vn.edu.ptithcm.consulting;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import vn.edu.ptithcm.consulting.service.ConfigService;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigPolicyTest {
 @Test void readsLegacySnapshotWithNewDefaults() {
  var service=new ConfigService(null,null,new ObjectMapper());
  var policy=service.restore("""
   {"maxActive":5,"minBookHours":24,"maxBookDays":30,"slotMinutes":30,
    "cancelBeforeHours":10,"respondHours":24,"noShowLimit":3,"blockDays":14}
   """);
  assertThat(policy).isEqualTo(new ConfigService.Policy(5,24,30,30,10,24,3,14,24,12,30,6));
  assertThat(service.restore(service.snapshot(policy))).isEqualTo(policy);
 }
}
