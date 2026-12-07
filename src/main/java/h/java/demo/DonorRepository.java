package h.java.demo;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DonorRepository extends JpaRepository<Donor, Long> {
    @Query("""
            select donor from Donor donor
            where donor.bloodGroup in :compatibleGroups
              and donor.isAvailable = true
              and (:city is null or lower(donor.city) = lower(:city))
              and not exists (
                  select pending.id from PendingDonation pending
                  where pending.donor = donor
                    and pending.status = :pendingStatus
              )
            """)
    List<Donor> findCommunityDonors(
            @Param("compatibleGroups") List<String> compatibleGroups,
            @Param("city") String city,
            @Param("pendingStatus") PendingDonationStatus pendingStatus);
}
