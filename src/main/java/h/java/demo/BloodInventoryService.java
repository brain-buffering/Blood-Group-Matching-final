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
public class BloodInventoryService {
    private static final List<String> BLOOD_GROUPS = List.of("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-");
    private static final Set<String> VALID_BLOOD_GROUPS = Set.copyOf(BLOOD_GROUPS);

    private final HospitalInventoryRepository inventoryRepository;
    private final InventoryEntryRepository entryRepository;

    public BloodInventoryService(
            HospitalInventoryRepository inventoryRepository,
            InventoryEntryRepository entryRepository) {
        this.inventoryRepository = inventoryRepository;
        this.entryRepository = entryRepository;
    }

    @Transactional
    public InventorySnapshot getInventory(String hospitalName) {
        String normalizedHospital = normalizeHospitalName(hospitalName);
        HospitalInventory inventory = findOrCreateInventory(normalizedHospital);
        List<StockView> stocks = BLOOD_GROUPS.stream()
                .map(group -> new StockView(group, inventory.getBags(group)))
                .toList();
        return new InventorySnapshot(
                inventory.getHospitalName(),
                inventory.getAPositiveBags(),
                inventory.getANegativeBags(),
                inventory.getBPositiveBags(),
                inventory.getBNegativeBags(),
                inventory.getOPositiveBags(),
                inventory.getONegativeBags(),
                inventory.getABPositiveBags(),
                inventory.getABNegativeBags(),
                inventory.getTotalBags(),
                stocks,
                entryRepository.findTop20ByHospitalNameOrderByRecordedAtDescIdDesc(normalizedHospital));
    }

    @Transactional
    public InventoryEntry record(String hospitalName, String bloodGroup, Integer bags, InventoryAction action, String recordedBy) {
        String normalizedHospital = normalizeHospitalName(hospitalName);
        String normalizedGroup = bloodGroup == null ? "" : bloodGroup.trim().toUpperCase(Locale.ROOT);
        if (!VALID_BLOOD_GROUPS.contains(normalizedGroup)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid blood group.");
        }
        if (bags == null || bags <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blood bags must be a positive whole number.");
        }
        if (action == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose donated or received.");
        }

        findOrCreateInventory(normalizedHospital);
        HospitalInventory inventory = inventoryRepository.findByHospitalNameForUpdate(normalizedHospital)
                .orElseThrow(() -> new IllegalStateException("Hospital inventory could not be initialized."));
        int currentBags = inventory.getBags(normalizedGroup);

        if (action == InventoryAction.DONATED) {
            if (bags > Integer.MAX_VALUE - currentBags || bags > Integer.MAX_VALUE - inventory.getTotalBags()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The resulting stock amount is too large.");
            }
            inventory.setBags(normalizedGroup, currentBags + bags);
            inventory.setTotalBags(inventory.getTotalBags() + bags);
        } else {
            if (bags > currentBags) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "There are not enough blood bags available for this blood group.");
            }
            inventory.setBags(normalizedGroup, currentBags - bags);
            inventory.setTotalBags(inventory.getTotalBags() - bags);
        }

        inventoryRepository.save(inventory);
        return entryRepository.save(new InventoryEntry(
                normalizedHospital, normalizedGroup, action, bags, LocalDateTime.now(), recordedBy));
    }

    private String normalizeHospitalName(String hospitalName) {
        if (hospitalName == null || hospitalName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital name is required.");
        }
        return hospitalName.trim().toLowerCase(Locale.ROOT);
    }

    private synchronized HospitalInventory findOrCreateInventory(String hospitalName) {
        return inventoryRepository.findById(hospitalName)
                .orElseGet(() -> inventoryRepository.save(new HospitalInventory(hospitalName)));
    }

    public record StockView(String bloodGroup, int availableBags) {}

    public record InventorySnapshot(
            String hospitalName,
            int aPositiveBags,
            int aNegativeBags,
            int bPositiveBags,
            int bNegativeBags,
            int oPositiveBags,
            int oNegativeBags,
            int abPositiveBags,
            int abNegativeBags,
            int totalBags,
            List<StockView> stocks,
            List<InventoryEntry> entries) {}
}
