package h.java.demo;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class DonationService {
    private static final Set<String> VALID_BLOOD_GROUPS = Set.of(
            "A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-");

    private final DonorRepository donorRepository;
    private final PendingDonationRepository pendingDonationRepository;
    private final HospitalDirectory hospitalDirectory;
    private final BloodInventoryService inventoryService;

    public DonationService(
            DonorRepository donorRepository,
            PendingDonationRepository pendingDonationRepository,
            HospitalDirectory hospitalDirectory,
            BloodInventoryService inventoryService) {
        this.donorRepository = donorRepository;
        this.pendingDonationRepository = pendingDonationRepository;
        this.hospitalDirectory = hospitalDirectory;
        this.inventoryService = inventoryService;
    }

    @Transactional
    public Donor registerDonor(Donor donor) {
        String hospitalName = donor.getHospitalName();
        if (hospitalName == null || hospitalName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a hospital or enter its name.");
        }
        hospitalName = hospitalName.trim();
        if (hospitalName.length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital name must be 200 characters or fewer.");
        }

        String hospitalUsername = donor.getHospitalUsername();
        if (hospitalUsername != null && !hospitalUsername.isBlank()) {
            hospitalUsername = hospitalUsername.trim().toLowerCase(Locale.ROOT);
            if (!hospitalDirectory.containsHospital(hospitalUsername)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a configured hospital or submit it as an unlisted hospital.");
            }
        } else {
            hospitalUsername = null;
        }

        String bloodGroup = donor.getBloodGroup() == null
                ? ""
                : donor.getBloodGroup().trim().toUpperCase(Locale.ROOT);
        if (!VALID_BLOOD_GROUPS.contains(bloodGroup)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid blood group.");
        }

        donor.setHospitalName(hospitalName);
        donor.setHospitalUsername(hospitalUsername);
        donor.setBloodGroup(bloodGroup);
        donor.setIsAvailable(false);
        Donor savedDonor = donorRepository.save(donor);
        pendingDonationRepository.save(new PendingDonation(
                savedDonor,
                hospitalUsername,
                hospitalName,
                savedDonor.getBloodGroup(),
                LocalDateTime.now()));
        return savedDonor;
    }

    @Transactional(readOnly = true)
    public List<PendingDonationView> getPendingDonations(String hospitalUsername) {
        String normalizedHospital = normalizeHospitalUsername(hospitalUsername);
        return pendingDonationRepository
                .findByHospitalUsernameAndStatusOrderBySubmittedAtAscIdAsc(
                        normalizedHospital, PendingDonationStatus.PENDING)
                .stream()
                .map(this::toView)
                .toList();
    }

    @Transactional
    public PendingDonationView confirmDonation(Long id, String hospitalUsername) {
        String normalizedHospital = normalizeHospitalUsername(hospitalUsername);
        PendingDonation donation = pendingDonationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending donation not found."));
        if (!normalizedHospital.equals(donation.getHospitalUsername())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending donation not found.");
        }
        if (donation.getStatus() != PendingDonationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This donation has already been confirmed.");
        }

        inventoryService.record(
                normalizedHospital,
                donation.getBloodGroup(),
                1,
                InventoryAction.DONATED,
                normalizedHospital);
        donation.setStatus(PendingDonationStatus.CONFIRMED);
        donation.setConfirmedAt(LocalDateTime.now());
        donation.setConfirmedBy(normalizedHospital);
        Donor donor = donation.getDonor();
        donor.setIsAvailable(true);
        donorRepository.save(donor);
        pendingDonationRepository.save(donation);
        return toView(donation);
    }

    private String normalizeHospitalUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital username is required.");
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private PendingDonationView toView(PendingDonation donation) {
        Donor donor = donation.getDonor();
        return new PendingDonationView(
                donation.getId(),
                donor.getName(),
                donation.getBloodGroup(),
                donor.getCity(),
                donor.getPhone(),
                donation.getHospitalName(),
                donation.getSubmittedAt());
    }

    public record PendingDonationView(
            Long id,
            String donorName,
            String bloodGroup,
            String city,
            String phone,
            String hospitalName,
            LocalDateTime submittedAt) {}
}
