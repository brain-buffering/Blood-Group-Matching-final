package h.java.demo;


import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DonorRepository extends JpaRepository<Donor, Long> {
    List<Donor> findByBloodGroupInAndCityIgnoreCaseAndIsAvailableTrue(List<String> compatibleGroups, String city);
    List<Donor> findByBloodGroupInAndIsAvailableTrue(List<String> compatibleGroups);
}
