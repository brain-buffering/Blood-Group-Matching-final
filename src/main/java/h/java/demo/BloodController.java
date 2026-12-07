package h.java.demo;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.Authentication;
import java.util.*;

@RestController
@RequestMapping("/api")
public class BloodController {

    private final DonorRepository donorRepo;
    private final RequestRepository requestRepo;
    private final BloodInventoryService inventoryService;
    private final HospitalDirectory hospitalDirectory;
    private final DonationService donationService;

    public BloodController(
            DonorRepository donorRepo,
            RequestRepository requestRepo,
            BloodInventoryService inventoryService,
            HospitalDirectory hospitalDirectory,
            DonationService donationService) {
        this.donorRepo = donorRepo;
        this.requestRepo = requestRepo;
        this.inventoryService = inventoryService;
        this.hospitalDirectory = hospitalDirectory;
        this.donationService = donationService;
    }

    // 1. Register a new donor
    @PostMapping("/donors")
    public Donor addDonor(@RequestBody Donor donor) {
        return donationService.registerDonor(donor);
    }

    @GetMapping("/hospitals")
    public List<String> getHospitals() {
        return hospitalDirectory.hospitalUsernames();
    }

    @GetMapping("/hospital/donations/pending")
    public List<DonationService.PendingDonationView> getPendingDonations(Authentication authentication) {
        return donationService.getPendingDonations(authentication.getName());
    }

    @PostMapping("/hospital/donations/{id}/confirm")
    public DonationService.PendingDonationView confirmDonation(
            @PathVariable Long id,
            Authentication authentication) {
        return donationService.confirmDonation(id, authentication.getName());
    }

    // 2. Smart Blood Group Matching Search
    @GetMapping("/donors/match")
    public List<Donor> findMatchingDonors(@RequestParam String bloodGroup, @RequestParam(required = false) String city) {
        List<String> compatible = getCompatibleDonorGroups(bloodGroup.toUpperCase().trim());
        String normalizedCity = city == null || city.isBlank() ? null : city.trim();
        return donorRepo.findCommunityDonors(compatible, normalizedCity, PendingDonationStatus.PENDING);
    }

    // 3. Post an urgent blood request
    @PostMapping("/requests")
    public BloodRequest addRequest(@RequestBody BloodRequest req) {
        req.setRequiredBloodGroup(req.getRequiredBloodGroup().toUpperCase().trim());
        return requestRepo.save(req);
    }

    // 4. Get all urgent blood requests
    @GetMapping("/requests")
    public List<BloodRequest> getAllRequests() {
        return requestRepo.findAll();
    }

    @GetMapping("/csrf")
    public Map<String, String> getCsrfToken(CsrfToken csrfToken) {
        return Map.of("parameterName", csrfToken.getParameterName(), "token", csrfToken.getToken());
    }

    @GetMapping("/hospital/inventory")
    public BloodInventoryService.InventorySnapshot getHospitalInventory(Authentication authentication) {
        return inventoryService.getInventory(authentication.getName());
    }

    @PostMapping("/hospital/inventory")
    public InventoryEntry recordInventoryEntry(
            @RequestBody InventoryEntryRequest request,
            Authentication authentication) {
        return inventoryService.record(
                authentication.getName(),
                request.bloodGroup(),
                request.bags(),
                request.action(),
                authentication.getName());
    }

    public record InventoryEntryRequest(String bloodGroup, Integer bags, InventoryAction action) {}

    // Medical Compatibility Rules (Who can donate to whom)
    private List<String> getCompatibleDonorGroups(String recipient) {
        return switch (recipient) {
            case "O-"  -> List.of("O-");
            case "O+"  -> List.of("O-", "O+");
            case "A-"  -> List.of("O-", "A-");
            case "A+"  -> List.of("O-", "O+", "A-", "A+");
            case "B-"  -> List.of("O-", "B-");
            case "B+"  -> List.of("O-", "O+", "B-", "B+");
            case "AB-" -> List.of("O-", "A-", "B-", "AB-");
            case "AB+" -> List.of("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+");
            default    -> List.of(recipient);
        };
    }
}
