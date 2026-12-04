package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.*;
import vn.edu.ptithcm.consulting.repository.AppointmentRepository;
import vn.edu.ptithcm.consulting.security.Actor;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
@Service @RequiredArgsConstructor
public class FileService {
 private final AppointmentService service; private final AppointmentRepository appointments;
 @Value("${app.upload-dir}") private String directory;
 public record Download(Resource resource,String name,String mime) {}
 public static String validate(String filename,String mime,byte[] bytes) {
  if(bytes.length==0||bytes.length>5*1024*1024) throw BusinessException.bad("INVALID_FILE","Tệp phải có nội dung và không vượt quá 5 MB");
  String ext=filename==null?"":filename.substring(filename.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
  boolean valid=switch(ext) {
   case "pdf" -> "application/pdf".equals(mime)&&prefix(bytes,new byte[]{37,80,68,70,45});
   case "png" -> "image/png".equals(mime)&&prefix(bytes,new byte[]{(byte)137,80,78,71,13,10,26,10});
   case "jpg" -> "image/jpeg".equals(mime)&&prefix(bytes,new byte[]{(byte)255,(byte)216,(byte)255});
   case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(mime)&&docx(bytes);
   default -> false;
  };
  if(!valid) throw BusinessException.bad("INVALID_FILE","Chỉ nhận PDF, DOCX, PNG, JPG; đuôi, MIME và chữ ký tệp phải khớp"); return ext;
 }
 private static boolean prefix(byte[] b,byte[] magic) { return b.length>=magic.length&&Arrays.equals(Arrays.copyOf(b,magic.length),magic); }
 private static boolean docx(byte[] b) {
  if(!prefix(b,new byte[]{80,75,3,4})) return false;
  boolean content=false,document=false; long total=0; int count=0;
  try(var zip=new ZipInputStream(new ByteArrayInputStream(b))) { ZipEntry entry; byte[] buffer=new byte[8192];
   while((entry=zip.getNextEntry())!=null) { if(++count>2048) return false; content|=entry.getName().equals("[Content_Types].xml"); document|=entry.getName().equals("word/document.xml"); int n; while((n=zip.read(buffer))!=-1) { total+=n; if(total>50*1024*1024) return false; } }
  } catch(IOException e) { return false; } return content&&document;
 }
 @Transactional(rollbackFor=IOException.class) public void upload(Actor actor,Long id,MultipartFile file) throws IOException {
  var a=service.locked(id); if(!actor.id().equals(a.studentId)) throw BusinessException.forbidden("NOT_OWNER","Chỉ sinh viên của lịch hẹn được tải tệp lên");
  byte[] bytes=file.getBytes(); String ext=validate(file.getOriginalFilename(),file.getContentType(),bytes);
  Path dir=Path.of(directory).toAbsolutePath().normalize(); Files.createDirectories(dir); String name=UUID.randomUUID()+"."+ext; Path target=dir.resolve(name);
  try { Files.write(target,bytes,StandardOpenOption.CREATE_NEW); } catch(IOException e) { Files.deleteIfExists(target); throw e; }
  String old=a.attachmentUrl; a.attachmentUrl=name;
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
   @Override public void afterCompletion(int status) { try { if(status!=STATUS_COMMITTED) Files.deleteIfExists(target); else if(old!=null) Files.deleteIfExists(safe(old)); } catch(IOException ignored) {} }
  });
 }
 private Path safe(String name) { Path dir=Path.of(directory).toAbsolutePath().normalize(); Path p=dir.resolve(name).normalize(); if(!p.startsWith(dir)||!p.getParent().equals(dir)) throw BusinessException.missing(); return p; }
 @Transactional(readOnly=true) public Download download(Actor actor,Long id) {
  var a=appointments.findById(id).orElseThrow(BusinessException::missing); service.downloadParticipant(actor,a); if(a.attachmentUrl==null) throw BusinessException.missing(); Path path=safe(a.attachmentUrl); if(!Files.isRegularFile(path)) throw BusinessException.missing();
  String ext=a.attachmentUrl.substring(a.attachmentUrl.lastIndexOf('.')+1); String mime=switch(ext) { case "pdf"->"application/pdf"; case "png"->"image/png"; case "jpg"->"image/jpeg"; default->"application/vnd.openxmlformats-officedocument.wordprocessingml.document"; };
  return new Download(new FileSystemResource(path),"tai-lieu-"+a.code+"."+ext,mime);
 }
}
