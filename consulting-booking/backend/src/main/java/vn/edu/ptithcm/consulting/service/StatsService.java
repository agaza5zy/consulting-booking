package vn.edu.ptithcm.consulting.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptithcm.consulting.repository.StatsRepository;
import java.time.LocalDateTime;
import java.util.*;
import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
@Service @RequiredArgsConstructor
public class StatsService {
 private final StatsRepository stats;
 private final vn.edu.ptithcm.consulting.repository.TopicSessionRepository topics;
 public record Metric(String label,long total,long completed,long noShow,long cancelled,long rejected,long expired,long confirmedOrLater,Double averageRating,double completionRate,double cancellationRate,double noShowRate) {}
 public record TopicMetrics(long sessions,double fillRate,double noShowRate) {}
 public record Report(Metric summary,List<Metric> groups,List<Metric> topLecturers,TopicMetrics topics) {}
 private Metric map(StatsRepository.Row r,boolean personal) { long terminal=r.completed()+r.noShow()+r.cancelled()+r.rejected()+r.expired(); long attendance=r.completed()+r.noShow(); return new Metric(r.label(),r.total(),r.completed(),r.noShow(),r.cancelled(),r.rejected(),r.expired(),r.confirmedOrLater(),r.averageRating(),rate(r.completed(),terminal),rate(r.cancelled(),terminal),rate(r.noShow(),personal?attendance:terminal)); }
 private double rate(long n,long d) { return d==0?0:Math.round(n*1000.0/d)/10.0; }
 @Transactional(readOnly=true) public Report report(String group,Integer department,LocalDateTime from,LocalDateTime to,Long lecturer) {
  if(from!=null&&to!=null&&!from.isBefore(to)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ");
  var all=stats.aggregate("all",department,from,to,lecturer); var empty=new StatsRepository.Row("Tất cả",0,0,0,0,0,0,0,null);
  var topic=topics.summary(department,from,to,lecturer);
  var topicMetrics=new TopicMetrics(topic.getSessions(),rate(topic.getFilled(),topic.getCapacity()),rate(topic.getAbsent(),topic.getAttended()+topic.getAbsent()));
  return new Report(map(all.isEmpty()?empty:all.get(0),lecturer!=null),stats.aggregate(group,department,from,to,lecturer).stream().map(r->map(r,lecturer!=null)).toList(),stats.aggregate("lecturer",department,from,to,lecturer).stream().filter(r->r.confirmedOrLater()>0).limit(10).map(r->map(r,lecturer!=null)).toList(),topicMetrics);
 }
 public byte[] excel(Report report) throws IOException {
  try(var w=new XSSFWorkbook();var out=new ByteArrayOutputStream()) { var s=w.createSheet("ThongKe"); String[] headers={"Nhóm","Tổng lịch","Hoàn thành","Vắng mặt","Đã hủy","Từ chối","Hết hạn","Xác nhận trở lên","Điểm TB","Tỷ lệ hoàn thành (%)","Tỷ lệ hủy (%)","Tỷ lệ vắng (%)"}; var head=s.createRow(0); for(int i=0;i<headers.length;i++) head.createCell(i).setCellValue(headers[i]);
   var rows=new ArrayList<Metric>(); rows.add(report.summary()); rows.addAll(report.groups()); rows.addAll(report.topLecturers()); int index=1;
   for(var m:rows) { var r=s.createRow(index++); r.createCell(0).setCellValue(m.label()); double[] numbers={m.total(),m.completed(),m.noShow(),m.cancelled(),m.rejected(),m.expired(),m.confirmedOrLater(),m.averageRating()==null?0:m.averageRating(),m.completionRate(),m.cancellationRate(),m.noShowRate()}; for(int i=0;i<numbers.length;i++) r.createCell(i+1).setCellValue(numbers[i]); }
   s.createFreezePane(1,1); s.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0,index-1,0,headers.length-1)); for(int i=0;i<headers.length;i++) s.autoSizeColumn(i); w.write(out); return out.toByteArray(); }
 }
}
