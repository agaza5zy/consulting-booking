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
@RestController @RequestMapping("/api/notifications") @RequiredArgsConstructor
public class NotificationController {
 private final NotificationService service;
 @GetMapping public PageResult<NotificationView> list(@AuthenticationPrincipal Actor a,@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) { return service.list(a.id(),Pages.check(p,"id","createdAt","read")); }
 @GetMapping("/unread") public Map<String,Long> unread(@AuthenticationPrincipal Actor a) { return Map.of("count",service.unread(a.id())); }
 @PatchMapping("/{id}/read") public void read(@AuthenticationPrincipal Actor a,@PathVariable Long id) { service.read(a.id(),id); }
}
