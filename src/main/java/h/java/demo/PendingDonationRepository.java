package h.java.demo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PendingDonationRepository extends JpaRepository<PendingDonation, Long> {
    List<PendingDonation> findByHospitalUsernameAndStatusOrderBySubmittedAtAscIdAsc(
            String hospitalUsername,
            PendingDonationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select donation from PendingDonation donation where donation.id = :id")
    Optional<PendingDonation> findByIdForUpdate(@Param("id") Long id);
}
