package h.java.demo;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestRepository extends JpaRepository<BloodRequest, Long> {
}