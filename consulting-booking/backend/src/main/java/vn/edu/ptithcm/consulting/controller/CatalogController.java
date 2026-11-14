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
public class CatalogController {
 private final CatalogService catalogs;
 @GetMapping("/departments") public List<DepartmentView> departments() { return catalogs.departments(); }
 @GetMapping("/fields") public List<FieldView> fields(@AuthenticationPrincipal Actor a,@RequestParam(defaultValue="false") boolean all) { return catalogs.fields(all&&a.role()==Role.ADMIN); }
 @PostMapping("/admin/departments") @PreAuthorize("hasRole('ADMIN')") public DepartmentView department(@Valid @RequestBody DepartmentInput r) { return catalogs.department(null,r); }
 @PutMapping("/admin/departments/{id}") @PreAuthorize("hasRole('ADMIN')") public DepartmentView department(@PathVariable Integer id,@Valid @RequestBody DepartmentInput r) { return catalogs.department(id,r); }
 @DeleteMapping("/admin/departments/{id}") @PreAuthorize("hasRole('ADMIN')") public void deleteDepartment(@PathVariable Integer id) { catalogs.deleteDepartment(id); }
 @PostMapping("/admin/fields") @PreAuthorize("hasRole('ADMIN')") public FieldView field(@Valid @RequestBody FieldInput r) { return catalogs.field(null,r); }
 @PutMapping("/admin/fields/{id}") @PreAuthorize("hasRole('ADMIN')") public FieldView field(@PathVariable Integer id,@Valid @RequestBody FieldInput r) { return catalogs.field(id,r); }
 @DeleteMapping("/admin/fields/{id}") @PreAuthorize("hasRole('ADMIN')") public void deleteField(@PathVariable Integer id) { catalogs.deleteField(id); }
}
