package h.java.demo;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class BloodController {

    private final DonorRepository donorRepo;
    private final RequestRepository requestRepo;

    public BloodController(DonorRepository donorRepo, RequestRepository requestRepo) {
        this.donorRepo = donorRepo;
        this.requestRepo = requestRepo;
    }

    // 1. Register a new donor
    @PostMapping("/donors")
    public Donor addDonor(@RequestBody Donor donor) {
        donor.setBloodGroup(donor.getBloodGroup().toUpperCase().trim());
        donor.setIsAvailable(true);
        return donorRepo.save(donor);
    }

    // 2. Smart Blood Group Matching Search
    @GetMapping("/donors/match")
    public List<Donor> findMatchingDonors(@RequestParam String bloodGroup, @RequestParam(required = false) String city) {
        List<String> compatible = getCompatibleDonorGroups(bloodGroup.toUpperCase().trim());
        if (city != null && !city.trim().isEmpty()) {
            return donorRepo.findByBloodGroupInAndCityIgnoreCaseAndIsAvailableTrue(compatible, city.trim());
        }
        return donorRepo.findByBloodGroupInAndIsAvailableTrue(compatible);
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
