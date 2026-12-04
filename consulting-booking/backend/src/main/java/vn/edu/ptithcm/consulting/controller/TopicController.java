package vn.edu.ptithcm.consulting.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.security.Actor;
import vn.edu.ptithcm.consulting.service.TopicSessionService;
import vn.edu.ptithcm.consulting.util.Pages;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class TopicController {
 private final TopicSessionService topics;
 private static final String STUDENT="hasRole('STUDENT')";
 private static final String LECTURER="hasRole('LECTURER')";
 private static final TopicFilter NONE=new TopicFilter(null,null,null,null,null,null,false);
 private Pageable page(Pageable p) { return Pages.check(p,"id","createdAt","status","code","registrationDeadline"); }

 @GetMapping("/topics") @PreAuthorize(STUDENT)
 public PageResult<TopicView> discover(@AuthenticationPrincipal Actor actor,@ModelAttribute TopicFilter filter,
                                      @PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p,
                                      @RequestParam(required=false) Long lecturerId) {
  return topics.list(actor.id(),lecturerId,filter,false,true,page(p));
 }
 @GetMapping("/topics/mine") @PreAuthorize(STUDENT)
 public PageResult<TopicView> mine(@AuthenticationPrincipal Actor actor,@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) {
  return topics.list(actor.id(),null,NONE,true,false,page(p));
 }
 @GetMapping("/topics/{id}") @PreAuthorize(STUDENT)
 public TopicView detail(@AuthenticationPrincipal Actor actor,@PathVariable Long id) {
  return topics.get(actor.id(),id);
 }
 @PostMapping("/topics/{id}/register") @PreAuthorize(STUDENT)
 public TopicView register(@AuthenticationPrincipal Actor actor,@PathVariable Long id,@Valid @RequestBody(required=false) TopicQuestion input) {
  return topics.register(actor.id(),id,input==null?new TopicQuestion(null):input);
 }
 @PostMapping("/topics/{id}/unregister") @PreAuthorize(STUDENT)
 public TopicView unregister(@AuthenticationPrincipal Actor actor,@PathVariable Long id) {
  return topics.unregister(actor.id(),id);
 }
 @PostMapping("/topics/{id}/feedback") @PreAuthorize(STUDENT) @ResponseStatus(HttpStatus.CREATED)
 public TopicFeedbackView feedback(@AuthenticationPrincipal Actor actor,@PathVariable Long id,@Valid @RequestBody Review input) {
  return topics.review(actor.id(),id,input);
 }

 @PostMapping("/lecturer/topics") @PreAuthorize(LECTURER) @ResponseStatus(HttpStatus.CREATED)
 public TopicView create(@AuthenticationPrincipal Actor actor,@Valid @RequestBody TopicCreate input) {
  return topics.create(actor.id(),input);
 }
 @GetMapping("/lecturer/topics") @PreAuthorize(LECTURER)
 public PageResult<TopicView> lecturer(@AuthenticationPrincipal Actor actor,@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) {
  return topics.list(null,actor.id(),NONE,false,false,page(p));
 }
 @GetMapping("/admin/topics") @PreAuthorize("hasRole('ADMIN')")
 public PageResult<TopicView> admin(@PageableDefault(sort="createdAt",direction=Sort.Direction.DESC) Pageable p) {
  return topics.list(null,null,NONE,false,false,page(p));
 }
 @GetMapping("/lecturer/topics/{id}") @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
 public TopicView manage(@AuthenticationPrincipal Actor actor,@PathVariable Long id) {
  return topics.manage(actor.role()==vn.edu.ptithcm.consulting.entity.Role.ADMIN?null:actor.id(),id);
 }
 @PostMapping("/lecturer/topics/{id}/cancel") @PreAuthorize(LECTURER)
 public TopicView cancel(@AuthenticationPrincipal Actor actor,@PathVariable Long id,@Valid @RequestBody Cancel input) {
  return topics.cancel(actor.id(),id,input);
 }
 @PostMapping("/lecturer/topics/{id}/result") @PreAuthorize(LECTURER)
 public TopicView result(@AuthenticationPrincipal Actor actor,@PathVariable Long id,@Valid @RequestBody TopicResult input) {
  return topics.result(actor.id(),id,input);
 }
}
