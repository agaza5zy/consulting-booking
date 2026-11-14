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
@RestController @RequestMapping("/api/admin") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AdminController {
 private final AccountService accounts; private final ImportService imports; private final ConfigService configs; private final StatsService stats;
 @GetMapping("/users") public PageResult<UserView> users(@RequestParam(defaultValue="") String q,@RequestParam(required=false) Role role,Pageable p) { return accounts.list(q,role,Pages.check(p,"id","fullName","email","role","status","createdAt")); }
 @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED) public UserView create(@AuthenticationPrincipal Actor a,@Valid @RequestBody Account r) { return accounts.create(a.id(),r); }
 @PutMapping("/users/{id}") public UserView edit(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody AccountEdit r) { return accounts.edit(a.id(),id,r); }
 @PatchMapping("/users/{id}/status") public void status(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody Status r) { accounts.status(a.id(),id,r.status()); }
 @PostMapping("/users/{id}/unblock") public void unblock(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody Unblock r) { accounts.unblock(a.id(),id,r.resetCount()); }
 @PostMapping("/users/{id}/reset-no-show") public void resetNoShow(@AuthenticationPrincipal Actor a,@PathVariable Long id) { accounts.resetNoShow(a.id(),id); }
 @PostMapping(value="/users/import",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public ImportReport upload(@AuthenticationPrincipal Actor a,@RequestPart MultipartFile file) throws IOException { return imports.upload(a.id(),file); }
 @GetMapping("/users/template") public ResponseEntity<byte[]> template() throws IOException { return excel(imports.template(),"mau-tai-khoan.xlsx"); }
 @GetMapping("/configs") public List<ConfigView> configs() { return configs.list(); }
 @PutMapping("/configs/{key}") public void config(@AuthenticationPrincipal Actor a,@PathVariable String key,@Valid @RequestBody ConfigInput r) { configs.update(a.id(),key,r.value()); }
 @GetMapping("/stats") public StatsService.Report stats(@RequestParam(defaultValue="month") String group,@RequestParam(required=false) Integer departmentId,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) { return stats.report(group,departmentId,from,to,null); }
 @GetMapping("/stats/export") public ResponseEntity<byte[]> export(@RequestParam(defaultValue="month") String group,@RequestParam(required=false) Integer departmentId,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) throws IOException { return excel(stats.excel(stats.report(group,departmentId,from,to,null)),"bao-cao-tu-van.xlsx"); }
 private ResponseEntity<byte[]> excel(byte[] body,String name) { return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+name).contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(body); }
}
