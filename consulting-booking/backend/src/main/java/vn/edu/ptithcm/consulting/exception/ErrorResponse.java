package vn.edu.ptithcm.consulting.exception;
import java.time.LocalDateTime;
import java.util.List;
public record ErrorResponse(LocalDateTime timestamp,int status,String errorCode,String message,List<String> details,String path) {}
