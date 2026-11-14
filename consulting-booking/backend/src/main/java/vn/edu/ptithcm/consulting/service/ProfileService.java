package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import vn.edu.ptithcm.consulting.dto.Requests.Profile;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import vn.edu.ptithcm.consulting.util.Time;
import java.util.*;
@Service @RequiredArgsConstructor
public class ProfileService {
 private final UserRepository users; private final StudentRepository students; private final LecturerRepository lecturers; private final ConsultingFieldRepository fields; private final DepartmentRepository departments; private final FeedbackRepository feedback; private final ViewService views; private final Time time;
 @Transactional(readOnly=true) public UserView me(Long id) { return views.user(users.findById(id).orElseThrow(BusinessException::missing)); }
 @Transactional public UserView edit(Long id,Profile r) {
  var u=users.lock(id).orElseThrow(BusinessException::missing);
  if(r.avatarUrl()!=null&&!r.avatarUrl().isBlank()&&!r.avatarUrl().matches("https?://[^\\s]+")) throw BusinessException.bad("INVALID_AVATAR","Ảnh đại diện phải là URL HTTP hoặc HTTPS");
  u.avatarUrl=r.avatarUrl();
  if(u.role==Role.STUDENT) { if(r.fullName()!=null&&!r.fullName().isBlank()) u.fullName=r.fullName().trim(); if(r.phone()!=null) u.phone=r.phone(); var s=students.findById(id).orElseThrow(); s.className=r.className(); }
  if(u.role==Role.LECTURER) { var l=lecturers.findById(id).orElseThrow(); l.academicTitle=r.academicTitle(); l.officeRoom=r.officeRoom(); l.bio=r.bio();
   if(r.fieldIds()!=null) { for(Integer fid:r.fieldIds()) if(!fields.findById(fid).map(f->f.active).orElse(false)) throw BusinessException.bad("FIELD_INACTIVE","Lĩnh vực không tồn tại hoặc đã bị ẩn"); l.fieldIds.clear(); l.fieldIds.addAll(r.fieldIds()); }
  }
  u.updatedAt=time.now(); return views.user(u);
 }
 @Transactional(readOnly=true) public PageResult<LecturerView> search(String q,Integer departmentId,Integer fieldId,Pageable page) {
  var result=lecturers.search(q,departmentId,fieldId,page); var ids=result.getContent().stream().map(l->l.id).toList();
  var um=users.findAllById(ids).stream().collect(java.util.stream.Collectors.toMap(u->u.id,u->u));
  var dm=departments.findAllById(result.getContent().stream().map(l->l.departmentId).filter(Objects::nonNull).distinct().toList()).stream().collect(java.util.stream.Collectors.toMap(d->d.id,d->d.name));
  var fm=fields.findByActiveTrue().stream().collect(java.util.stream.Collectors.toMap(f->f.id,f->f.name));
  var averages=ids.isEmpty()?Map.<Long,Double>of():feedback.averages(ids).stream().collect(java.util.stream.Collectors.toMap(FeedbackRepository.Average::getLecturerId,FeedbackRepository.Average::getRating));
  return PageResult.of(result.map(l->new LecturerView(views.user(um.get(l.id),null,l),l.departmentId==null?null:dm.get(l.departmentId),l.fieldIds.stream().filter(fm::containsKey).map(fm::get).toList(),averages.get(l.id))));
 }
 @Transactional(readOnly=true) public LecturerView lecturer(Long id) {
  var u=users.findById(id).orElseThrow(BusinessException::missing); if(u.role!=Role.LECTURER||u.status!=UserStatus.ACTIVE) throw BusinessException.missing();
  var l=lecturers.findById(id).orElseThrow(); String dep=l.departmentId==null?null:departments.findById(l.departmentId).map(d->d.name).orElse(null);
  return new LecturerView(views.user(u),dep,fields.findAllById(l.fieldIds).stream().filter(f->f.active).map(f->f.name).toList(),feedback.average(id));
 }
 @Transactional(readOnly=true) public PageResult<FeedbackView> reviews(Long id,Pageable page) { return PageResult.of(feedback.byLecturer(id,page).map(f->new FeedbackView(f.id,f.appointmentId,f.rating,f.comment,f.createdAt))); }
}
