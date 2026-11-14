package vn.edu.ptithcm.consulting.repository;
import vn.edu.ptithcm.consulting.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface ConsultingFieldRepository extends JpaRepository<ConsultingField,Integer> {
boolean existsByName(String name); List<ConsultingField> findByActiveTrue();
}
