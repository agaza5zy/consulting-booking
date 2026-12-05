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
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class SlotController {
 private final SlotService slots;
 @GetMapping("/lecturers/{id}/slots") @PreAuthorize("hasRole('STUDENT')") public PageResult<SlotView> visible(@PathVariable Long id,@PageableDefault(sort="startTime") Pageable p) { return slots.visible(id,Pages.check(p,"id","startTime","endTime")); }
 @GetMapping("/lecturer/slots") @PreAuthorize("hasRole('LECTURER')") public PageResult<SlotView> mine(@AuthenticationPrincipal Actor a,@RequestParam(defaultValue="false") boolean includePast,@PageableDefault(sort="startTime") Pageable p) { return slots.mine(a.id(),includePast,Pages.check(p,"id","startTime","endTime","status")); }
 @PostMapping("/lecturer/slots") @PreAuthorize("hasRole('LECTURER')") @ResponseStatus(HttpStatus.CREATED) public SlotReport create(@AuthenticationPrincipal Actor a,@Valid @RequestBody Slots r) { return slots.create(a.id(),r); }
 @PatchMapping("/lecturer/slots/{id}") @PreAuthorize("hasRole('LECTURER')") public void state(@AuthenticationPrincipal Actor a,@PathVariable Long id,@Valid @RequestBody SlotState r) { slots.state(a.id(),id,r.status()); }
 @DeleteMapping("/lecturer/slots/{id}") @PreAuthorize("hasRole('LECTURER')") public void delete(@AuthenticationPrincipal Actor a,@PathVariable Long id) { slots.delete(a.id(),id); }
}
