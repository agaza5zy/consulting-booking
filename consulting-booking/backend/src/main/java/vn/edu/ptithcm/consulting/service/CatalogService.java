package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptithcm.consulting.repository.*;
import vn.edu.ptithcm.consulting.entity.*;
import vn.edu.ptithcm.consulting.dto.Requests.*;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import java.util.*;
@Service @RequiredArgsConstructor
public class CatalogService {
 private final TopicSessionRepository topics;
 private final DepartmentRepository departments; private final ConsultingFieldRepository fields; private final StudentRepository students; private final LecturerRepository lecturers; private final AppointmentRepository appointments;
 @Transactional(readOnly=true) public List<DepartmentView> departments() { return departments.findAll().stream().map(d->new DepartmentView(d.id,d.code,d.name,d.description)).toList(); }
 @Transactional(readOnly=true) public List<FieldView> fields(boolean all) { return (all?fields.findAll():fields.findByActiveTrue()).stream().map(f->new FieldView(f.id,f.name,f.description,f.active)).toList(); }
 @Transactional public DepartmentView department(Integer id,DepartmentInput r) { var d=id==null?new Department():departments.findById(id).orElseThrow(BusinessException::missing); d.code=r.code().trim(); d.name=r.name().trim(); d.description=r.description(); departments.saveAndFlush(d); return new DepartmentView(d.id,d.code,d.name,d.description); }
 @Transactional public void deleteDepartment(Integer id) { if(students.existsByDepartmentId(id)||lecturers.existsByDepartmentId(id)) throw BusinessException.conflict("DEPARTMENT_IN_USE","Không thể xóa khoa còn người dùng"); departments.delete(departments.findById(id).orElseThrow(BusinessException::missing)); }
 @Transactional public FieldView field(Integer id,FieldInput r) { var f=id==null?new ConsultingField():fields.findById(id).orElseThrow(BusinessException::missing); f.name=r.name().trim(); f.description=r.description(); f.active=r.active(); fields.saveAndFlush(f); return new FieldView(f.id,f.name,f.description,f.active); }
 @Transactional public void deleteField(Integer id) { var f=fields.findById(id).orElseThrow(BusinessException::missing); if(appointments.existsByFieldId(id)||topics.existsByFieldId(id)||lecturers.countUsingField(id)>0) f.active=false; else fields.delete(f); }
}
