package h.java.demo;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryEntryRepository extends JpaRepository<InventoryEntry, Long> {
    List<InventoryEntry> findTop20ByHospitalNameOrderByRecordedAtDescIdDesc(String hospitalName);
}
