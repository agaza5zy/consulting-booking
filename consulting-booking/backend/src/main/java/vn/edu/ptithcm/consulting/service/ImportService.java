package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import vn.edu.ptithcm.consulting.dto.Requests.Account;
import vn.edu.ptithcm.consulting.dto.Views.*;
import vn.edu.ptithcm.consulting.entity.Role;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import java.io.*;
import java.util.*;
@Service @RequiredArgsConstructor
public class ImportService {
 private final AccountService accounts;
 private static final String[] HEADERS={"email","fullName","phone","role","code","className","departmentId"};
 public byte[] template() throws IOException { try(var w=new XSSFWorkbook(); var out=new ByteArrayOutputStream()) { var s=w.createSheet("TaiKhoan"); var row=s.createRow(0); for(int i=0;i<HEADERS.length;i++) { row.createCell(i).setCellValue(HEADERS[i]); s.setColumnWidth(i,6500); } w.write(out); return out.toByteArray(); } }
 public ImportReport upload(Long actor,MultipartFile file) throws IOException {
  if(file.getOriginalFilename()==null||!file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".xlsx")) throw BusinessException.bad("INVALID_EXCEL","Vui lòng chọn tệp Excel .xlsx");
  int created=0; List<ImportError> errors=new ArrayList<>();
  try(var book=WorkbookFactory.create(file.getInputStream())) {
   if(book.getNumberOfSheets()==0) throw BusinessException.bad("INVALID_EXCEL","Tệp Excel không có trang tính");
   var sheet=book.getSheetAt(0); var format=new DataFormatter(Locale.ROOT); var header=sheet.getRow(0);
   for(int i=0;i<HEADERS.length;i++) if(header==null||!HEADERS[i].equals(format.formatCellValue(header.getCell(i)).trim())) throw BusinessException.bad("INVALID_EXCEL","Cột Excel phải theo thứ tự: "+String.join(", ",HEADERS));
   for(int i=1;i<=sheet.getLastRowNum();i++) {
    var row=sheet.getRow(i); if(row==null) continue; String[] v=new String[HEADERS.length]; for(int j=0;j<v.length;j++) v[j]=format.formatCellValue(row.getCell(j)).trim(); if(Arrays.stream(v).allMatch(String::isBlank)) continue;
    try { Role role=Role.valueOf(v[3]); if(role==Role.ADMIN) throw BusinessException.bad("INVALID_ROLE","Excel chỉ nhận STUDENT hoặc LECTURER");
     Integer dep=v[6].isBlank()?null:Integer.valueOf(v[6]); accounts.create(actor,new Account(v[0],v[1],v[2].isBlank()?null:v[2],role,v[4],v[5],dep)); created++;
    } catch(BusinessException e) { errors.add(new ImportError(i+1,e.getMessage())); }
    catch(NumberFormatException e) { errors.add(new ImportError(i+1,"Mã khoa phải là số nguyên")); }
    catch(IllegalArgumentException e) { errors.add(new ImportError(i+1,"Vai trò phải là STUDENT hoặc LECTURER")); }
    catch(org.springframework.dao.DataIntegrityViolationException e) { errors.add(new ImportError(i+1,"Email, mã tài khoản hoặc số điện thoại bị trùng")); }
   }
  } catch(org.apache.poi.EmptyFileException | org.apache.poi.UnsupportedFileFormatException e) { throw BusinessException.bad("INVALID_EXCEL","Tệp Excel không hợp lệ"); }
  accounts.importLog(actor,created,errors.size()); return new ImportReport(created,errors);
 }
}
