package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface SystemConfigRepository extends JpaRepository<SystemConfig,String> {

 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from SystemConfig c where c.configKey=:key") Optional<SystemConfig> lock(@Param("key") String key);
 @Modifying @Query(value="insert ignore into system_configs(config_key,config_value,description) values (:key,'0','Bộ đếm mã lịch nội bộ')",nativeQuery=true) void ensureSequence(@Param("key") String key);

}
