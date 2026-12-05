package vn.edu.ptithcm.consulting;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import vn.edu.ptithcm.consulting.repository.AppointmentRepository;
import vn.edu.ptithcm.consulting.scheduler.AppointmentJobs;
import vn.edu.ptithcm.consulting.service.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SlotSchedulerTest {
 @Test void createsJobsOnlyWhenEnabled() {
  var context=new ApplicationContextRunner()
   .withBean(AppointmentRepository.class,()->mock(AppointmentRepository.class))
   .withBean(AppointmentService.class,()->mock(AppointmentService.class))
   .withBean(SlotCleanupService.class,()->mock(SlotCleanupService.class))
   .withUserConfiguration(AppointmentJobs.class);
  context.withPropertyValues("app.scheduling-enabled=false").run(c->assertThat(c).doesNotHaveBean(AppointmentJobs.class));
  context.withPropertyValues("app.scheduling-enabled=true").run(c->assertThat(c).hasSingleBean(AppointmentJobs.class));
 }
}
