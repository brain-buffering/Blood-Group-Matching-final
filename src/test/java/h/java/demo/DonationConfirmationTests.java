package h.java.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "hospital.accounts={\"st-johns\":\"st-johns-test-password-345678\",\"manipal\":\"manipal-test-password-123456\",\"kims\":\"kims-test-password-987654\"}",
        "spring.datasource.url=jdbc:h2:mem:donation-confirmation-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false"
})
class DonationConfirmationTests {
    @Autowired
    private DonationService donationService;

    @Autowired
    private PendingDonationRepository pendingDonationRepository;

    @Autowired
    private HospitalInventoryRepository inventoryRepository;

    @Autowired
    private DonorRepository donorRepository;

    @Test
    void onlyAssignedHospitalConfirmationAddsStockAndOtherSubmissionsStayUnassigned() {
        Donor donor = donor("St Johns", "st-johns");
        donationService.registerDonor(donor);
        List<DonationService.PendingDonationView> pending = donationService.getPendingDonations("st-johns");

        assertEquals(1, pending.size());
        assertTrue(donorRepository.findCommunityDonors(
                List.of("O+"), null, PendingDonationStatus.PENDING).isEmpty());
        Donor existingPendingDonor = donorRepository.findAll().get(0);
        existingPendingDonor.setIsAvailable(true);
        donorRepository.save(existingPendingDonor);
        assertTrue(donorRepository.findCommunityDonors(
                List.of("O+"), null, PendingDonationStatus.PENDING).isEmpty());
        assertTrue(inventoryRepository.findById("st-johns").isEmpty());
        assertThrows(ResponseStatusException.class,
                () -> donationService.confirmDonation(pending.get(0).id(), "manipal"));
        assertTrue(inventoryRepository.findById("st-johns").isEmpty());

        donationService.confirmDonation(pending.get(0).id(), "st-johns");

        HospitalInventory inventory = inventoryRepository.findById("st-johns").orElseThrow();
        assertEquals(1, inventory.getOPositiveBags());
        assertEquals(1, inventory.getTotalBags());
        assertEquals(1, donorRepository.findCommunityDonors(
                List.of("O+"), null, PendingDonationStatus.PENDING).size());
        assertTrue(donationService.getPendingDonations("st-johns").isEmpty());
        assertThrows(ResponseStatusException.class,
                () -> donationService.confirmDonation(pending.get(0).id(), "st-johns"));

        donationService.registerDonor(donor("Small Clinic", null));
        assertTrue(donationService.getPendingDonations("st-johns").isEmpty());
        assertEquals(1, donorRepository.findCommunityDonors(
                List.of("O+"), null, PendingDonationStatus.PENDING).size());
        assertFalse(pendingDonationRepository.findAll().stream()
                .filter(item -> item.getHospitalUsername() == null)
                .toList()
                .isEmpty());
    }

    private Donor donor(String hospitalName, String hospitalUsername) {
        Donor donor = new Donor();
        donor.setName("Test Donor");
        donor.setBloodGroup("O+");
        donor.setCity("Test City");
        donor.setPhone("555-0101");
        donor.setHospitalName(hospitalName);
        donor.setHospitalUsername(hospitalUsername);
        return donor;
    }
}
