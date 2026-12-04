package vn.edu.ptithcm.consulting.controller;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.*;
import java.io.IOException;
import vn.edu.ptithcm.consulting.security.Actor;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.service.*;
import vn.edu.ptithcm.consulting.util.Pages;
@RestController @RequestMapping("/api/appointments") @RequiredArgsConstructor
public class AppointmentController {
 private final AppointmentService appointments; private final FileService files; private final GroupMembershipService groups;
 @GetMapping public PageResult<AppointmentView> list(@AuthenticationPrincipal Actor a,@RequestParam(required=false) AppointmentStatus status,@RequestParam(required=false) Long lecturerId,@RequestParam(required=false) Long studentId,@RequestParam(required=false) Boolean groupOnly,@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) { return appointments.list(a,status,lecturerId,studentId,groupOnly,false,Pages.check(p,"id","createdAt","status","code")); }
 @GetMapping("/group-invitations") @PreAuthorize("hasRole('STUDENT')")
 public PageResult<AppointmentView> invitations(@AuthenticationPrincipal Actor a,@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) {
  return appointments.list(a,null,null,null,true,true,Pages.check(p,"id","createdAt","status","code"));
 }
 @GetMapping("/group-candidates") @PreAuthorize("hasRole('STUDENT')")
 public PageResult<GroupCandidate> candidates(@AuthenticationPrincipal Actor a,@RequestParam String q,Pageable p) {
  if(q.strip().length()<2||q.length()>100) throw vn.edu.ptithcm.consulting.exception.BusinessException.bad("INVALID_SEARCH","Nhập từ 2 đến 100 ký tự để tìm sinh viên");
  return groups.search(a.id(),q,Pages.check(p));
 }
 @PostMapping("/{id}/group-response") @PreAuthorize("hasRole('STUDENT')")
 public void respond(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody GroupResponse input) {
  appointments.groupResponse(a.id(),id,input);
 }
 @GetMapping("/{id}") public AppointmentView get(@AuthenticationPrincipal Actor a,@PathVariable Long id) { return appointments.get(a,id); }
 @PostMapping @PreAuthorize("hasRole('STUDENT')") @ResponseStatus(HttpStatus.CREATED) public AppointmentView book(@AuthenticationPrincipal Actor a,@Valid @RequestBody Book r) { return appointments.book(a.id(),r); }
 @PostMapping("/{id}/decision") @PreAuthorize("hasRole('LECTURER')") public AppointmentView decide(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody Decision r) { return appointments.decide(a.id(),id,r); }
 @PostMapping("/{id}/cancel") @PreAuthorize("hasAnyRole('STUDENT','LECTURER')") public AppointmentView cancel(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody Cancel r) { return appointments.cancel(a,id,r); }
 @PostMapping("/{id}/result") @PreAuthorize("hasRole('LECTURER')") public AppointmentView result(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody Result r) { return appointments.result(a.id(),id,r); }
 @PostMapping("/{id}/feedback") @PreAuthorize("hasRole('STUDENT')") @ResponseStatus(HttpStatus.CREATED) public FeedbackView feedback(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody Review r) { return appointments.review(a.id(),id,r); }
 @PostMapping(value="/{id}/attachment",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @PreAuthorize("hasRole('STUDENT')") public void upload(@AuthenticationPrincipal Actor a,@PathVariable Long id,@RequestPart MultipartFile file) throws IOException { files.upload(a,id,file); }
 @GetMapping("/{id}/attachment") public ResponseEntity<Resource> download(@AuthenticationPrincipal Actor a,@PathVariable Long id) { var d=files.download(a,id); return ResponseEntity.ok().contentType(MediaType.parseMediaType(d.mime())).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+d.name()).header("X-Content-Type-Options","nosniff").body(d.resource()); }
}
