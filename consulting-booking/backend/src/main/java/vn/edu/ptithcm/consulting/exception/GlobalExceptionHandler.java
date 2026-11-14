package vn.edu.ptithcm.consulting.exception;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.*;
import vn.edu.ptithcm.consulting.util.Time;
@RestControllerAdvice @RequiredArgsConstructor @Slf4j
public class GlobalExceptionHandler {
 private final Time time;
 private ResponseEntity<ErrorResponse> response(int status,String code,String message,List<String> details,HttpServletRequest r) { return ResponseEntity.status(status).body(new ErrorResponse(time.now(),status,code,message,details,r.getRequestURI())); }
 @ExceptionHandler(BusinessException.class) ResponseEntity<ErrorResponse> business(BusinessException e,HttpServletRequest r) { return response(e.httpStatus.value(),e.errorCode,e.getMessage(),List.of(),r); }
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e,HttpServletRequest r) { return response(400,"VALIDATION_ERROR","Dữ liệu chưa hợp lệ. Vui lòng kiểm tra các trường đã nhập",e.getBindingResult().getFieldErrors().stream().map(x->x.getField()+": "+x.getDefaultMessage()).toList(),r); }
 @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class,ConstraintViolationException.class,IllegalArgumentException.class,org.springframework.web.bind.ServletRequestBindingException.class,org.springframework.web.multipart.support.MissingServletRequestPartException.class}) ResponseEntity<ErrorResponse> malformed(Exception e,HttpServletRequest r) { return response(400,"INVALID_INPUT","Dữ liệu hoặc định dạng yêu cầu không hợp lệ",List.of(),r); }
 @ExceptionHandler({org.springframework.web.servlet.resource.NoResourceFoundException.class,org.springframework.web.servlet.NoHandlerFoundException.class}) ResponseEntity<ErrorResponse> missing(Exception e,HttpServletRequest r) { return response(404,"NOT_FOUND","Không tìm thấy dữ liệu hoặc đường dẫn",List.of(),r); }
 @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ErrorResponse> denied(Exception e,HttpServletRequest r) { return response(403,"FORBIDDEN","Bạn không có quyền thực hiện thao tác này",List.of(),r); }
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ErrorResponse> duplicate(DataIntegrityViolationException e,HttpServletRequest r) {
  boolean slot=e.getMostSpecificCause().getMessage()!=null&&e.getMostSpecificCause().getMessage().contains("uk_active_slot");
  return response(409,slot?"SLOT_NOT_AVAILABLE":"DUPLICATE_DATA",slot?"Khung giờ không còn trống":"Dữ liệu bị trùng hoặc còn được sử dụng",List.of(),r);
 }
 @ExceptionHandler(PessimisticLockingFailureException.class) ResponseEntity<ErrorResponse> locked(Exception e,HttpServletRequest r) { return response(409,"CONCURRENT_CHANGE","Dữ liệu đang được cập nhật, vui lòng thử lại",List.of(),r); }
 @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<ErrorResponse> large(Exception e,HttpServletRequest r) { return response(400,"FILE_TOO_LARGE","Tệp tối đa 5 MB",List.of(),r); }
 @ExceptionHandler(Exception.class) ResponseEntity<ErrorResponse> unexpected(Exception e,HttpServletRequest r) { log.error("Lỗi xử lý {}: {}",r.getRequestURI(),e.getClass().getSimpleName()); return response(500,"INTERNAL_ERROR","Không thể xử lý yêu cầu lúc này",List.of(),r); }
}
