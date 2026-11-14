package vn.edu.ptithcm.consulting.exception;
import org.springframework.http.HttpStatus;
public class BusinessException extends RuntimeException {
 public final String errorCode;
 public final HttpStatus httpStatus;
 public BusinessException(String code,String message,HttpStatus status) { super(message); errorCode=code; httpStatus=status; }
 public static BusinessException bad(String code,String message) { return new BusinessException(code,message,HttpStatus.UNPROCESSABLE_ENTITY); }
 public static BusinessException conflict(String code,String message) { return new BusinessException(code,message,HttpStatus.CONFLICT); }
 public static BusinessException forbidden(String code,String message) { return new BusinessException(code,message,HttpStatus.FORBIDDEN); }
 public static BusinessException missing() { return new BusinessException("NOT_FOUND","Không tìm thấy dữ liệu",HttpStatus.NOT_FOUND); }
}
