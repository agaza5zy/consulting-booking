package vn.edu.ptithcm.consulting.util;
import org.springframework.data.domain.*;
import java.util.*;
public final class Pages {
 public static Pageable check(Pageable p,String... allowed) { var names=Set.of(allowed); if(p.getPageNumber()<0||p.getPageSize()<1||p.getPageSize()>100) throw new IllegalArgumentException(); for(var s:p.getSort()) if(!names.contains(s.getProperty())) throw new IllegalArgumentException(); return p; }
 private Pages() {}
}
