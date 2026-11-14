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
import org.springframework.format.annotation.DateTimeFormat;
import java.util.*;
import java.io.IOException;
import vn.edu.ptithcm.consulting.security.Actor;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.service.*;
import vn.edu.ptithcm.consulting.util.Pages;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class ProfileController {
 private final ProfileService profiles; private final StatsService stats;
 @GetMapping("/me") public UserView me(@AuthenticationPrincipal Actor a) { return profiles.me(a.id()); }
 @PutMapping("/me") public UserView edit(@AuthenticationPrincipal Actor a,@Valid @RequestBody Profile r) { return profiles.edit(a.id(),r); }
 @GetMapping("/lecturers") public PageResult<LecturerView> lecturers(@RequestParam(defaultValue="") String q,@RequestParam(required=false) Integer departmentId,@RequestParam(required=false) Integer fieldId,Pageable p) { return profiles.search(q,departmentId,fieldId,Pages.check(p,"id","departmentId")); }
 @GetMapping("/lecturers/{id}") public LecturerView lecturer(@PathVariable Long id) { return profiles.lecturer(id); }
 @GetMapping("/lecturers/{id}/feedbacks") public PageResult<FeedbackView> reviews(@PathVariable Long id,@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) { return profiles.reviews(id,Pages.check(p,"id","createdAt","rating")); }
 @GetMapping("/lecturer/stats") @PreAuthorize("hasRole('LECTURER')") public StatsService.Report stats(@AuthenticationPrincipal Actor a,@RequestParam(defaultValue="month") String group,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) { return stats.report(group,null,from,to,a.id()); }
 @GetMapping("/lecturer/stats/export") @PreAuthorize("hasRole('LECTURER')") public ResponseEntity<byte[]> export(@AuthenticationPrincipal Actor a,@RequestParam(defaultValue="month") String group,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) throws IOException { return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=thong-ke-ca-nhan.xlsx").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(stats.excel(stats.report(group,null,from,to,a.id()))); }
}
