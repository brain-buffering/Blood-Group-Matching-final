package h.java.demo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface HospitalInventoryRepository extends JpaRepository<HospitalInventory, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select inventory from HospitalInventory inventory where inventory.hospitalName = :hospitalName")
    Optional<HospitalInventory> findByHospitalNameForUpdate(@Param("hospitalName") String hospitalName);
}
