package vn.edu.ptithcm.consulting;
import java.time.*;
import java.util.concurrent.atomic.AtomicReference;
public class MutableClock extends Clock {
 private final AtomicReference<Instant> value=new AtomicReference<>(Instant.parse("2026-11-14T10:00:00Z"));
 public void set(Instant instant) { value.set(instant); }
 @Override public ZoneId getZone() { return ZoneId.of("Asia/Ho_Chi_Minh"); }
 @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant(),zone); }
 @Override public Instant instant() { return value.get(); }
}
