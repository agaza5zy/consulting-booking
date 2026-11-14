package vn.edu.ptithcm.consulting.repository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.LocalDateTime;
import java.util.*;
@Repository @RequiredArgsConstructor
public class StatsRepository {
 private final NamedParameterJdbcTemplate jdbc;
 public record Row(String label,long total,long completed,long noShow,long cancelled,long rejected,long expired,long confirmedOrLater,Double averageRating) {}
 private static final String AGG="count(*) total, sum(a.status='COMPLETED') completed, sum(a.status='NO_SHOW') noShow, sum(a.status='CANCELLED') cancelled, sum(a.status='REJECTED') rejected, sum(a.status='EXPIRED') expired, sum(a.status in ('CONFIRMED','IN_PROGRESS','COMPLETED','NO_SHOW')) confirmedOrLater, round(avg(f.rating),1) averageRating ";
 public List<Row> aggregate(String group,Integer department,LocalDateTime from,LocalDateTime to,Long lecturer) {
  String label=switch(group) { case "week"->"date_format(s.start_time,'%x-W%v')"; case "month"->"date_format(s.start_time,'%Y-%m')"; case "department"->"coalesce(d.name,'Chưa phân khoa')"; case "field"->"coalesce(cf.name,'Chưa chọn lĩnh vực')"; case "lecturer"->"concat(u.id, ' · ',u.full_name)"; case "all"->"'Tất cả'"; default->throw new IllegalArgumentException("Nhóm thống kê không hợp lệ"); };
  String sql="select "+label+" label, "+AGG+"from appointments a join availability_slots s on s.id=a.slot_id join lecturers l on l.user_id=a.lecturer_id join users u on u.id=l.user_id left join departments d on d.id=l.department_id left join consulting_fields cf on cf.id=a.field_id left join feedbacks f on f.appointment_id=a.id where (:department is null or l.department_id=:department) and (:fromDate is null or s.start_time>=:fromDate) and (:toDate is null or s.start_time<:toDate) and (:lecturer is null or a.lecturer_id=:lecturer) group by "+label+" order by "+(group.equals("lecturer")?"confirmedOrLater desc,label":"label");
  var args=new HashMap<String,Object>(); args.put("department",department); args.put("fromDate",from); args.put("toDate",to); args.put("lecturer",lecturer);
  return jdbc.query(sql,args,(rs,n)->new Row(rs.getString("label"),rs.getLong("total"),rs.getLong("completed"),rs.getLong("noShow"),rs.getLong("cancelled"),rs.getLong("rejected"),rs.getLong("expired"),rs.getLong("confirmedOrLater"),(Double)rs.getObject("averageRating",Double.class)));
 }
}
