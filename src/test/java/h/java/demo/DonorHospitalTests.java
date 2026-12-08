package h.java.demo;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DonorHospitalTests {
    private static final String ACCOUNTS_JSON = "{\"st-johns\":\"st-johns-test-password-345678\",\"manipal\":\"manipal-test-password-123456\",\"kims\":\"kims-test-password-987654\"}";

    @Test
    void registeredHospitalDonationCreatesPendingSubmissionWithoutChangingStock() {
        DonorRepository donorRepository = mock(DonorRepository.class);
        PendingDonationRepository pendingRepository = mock(PendingDonationRepository.class);
        BloodInventoryService inventoryService = mock(BloodInventoryService.class);
        HospitalDirectory directory = HospitalDirectory.fromAccountsJson(ACCOUNTS_JSON, new ObjectMapper());
        when(donorRepository.save(any(Donor.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(pendingRepository.save(any(PendingDonation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        DonationService service = new DonationService(donorRepository, pendingRepository, directory, inventoryService);
        Donor donor = donor("St Johns", "st-johns");

        Donor savedDonor = service.registerDonor(donor);

        assertEquals("St Johns", savedDonor.getHospitalName());
        assertEquals("st-johns", savedDonor.getHospitalUsername());
        assertEquals("O+", savedDonor.getBloodGroup());
        org.mockito.ArgumentCaptor<PendingDonation> captor = org.mockito.ArgumentCaptor.forClass(PendingDonation.class);
        verify(pendingRepository).save(captor.capture());
        assertEquals(PendingDonationStatus.PENDING, captor.getValue().getStatus());
        assertEquals("st-johns", captor.getValue().getHospitalUsername());
        assertEquals(List.of("kims", "manipal", "st-johns"), directory.hospitalUsernames());
        verify(inventoryService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void customHospitalCreatesAnUnassignedSubmissionWithoutChangingHospitalList() {
        DonorRepository donorRepository = mock(DonorRepository.class);
        PendingDonationRepository pendingRepository = mock(PendingDonationRepository.class);
        HospitalDirectory directory = HospitalDirectory.fromAccountsJson(ACCOUNTS_JSON, new ObjectMapper());
        when(donorRepository.save(any(Donor.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(pendingRepository.save(any(PendingDonation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        DonationService service = new DonationService(
                donorRepository, pendingRepository, directory, mock(BloodInventoryService.class));

        service.registerDonor(donor("Small Clinic", null));

        org.mockito.ArgumentCaptor<PendingDonation> captor = org.mockito.ArgumentCaptor.forClass(PendingDonation.class);
        verify(pendingRepository).save(captor.capture());
        assertNull(captor.getValue().getHospitalUsername());
        assertEquals("Small Clinic", captor.getValue().getHospitalName());
        assertEquals(List.of("kims", "manipal", "st-johns"), directory.hospitalUsernames());
    }

    @Test
    void hospitalConfirmationAddsOneBagAndCannotBeRepeated() {
        DonorRepository donorRepository = mock(DonorRepository.class);
        PendingDonationRepository pendingRepository = mock(PendingDonationRepository.class);
        BloodInventoryService inventoryService = mock(BloodInventoryService.class);
        HospitalDirectory directory = HospitalDirectory.fromAccountsJson(ACCOUNTS_JSON, new ObjectMapper());
        PendingDonation donation = new PendingDonation(
                donor("St Johns", "st-johns"),
                "st-johns",
                "St Johns",
                "O+",
                LocalDateTime.now());
        when(pendingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(pendingRepository.save(any(PendingDonation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        DonationService service = new DonationService(donorRepository, pendingRepository, directory, inventoryService);

        service.confirmDonation(1L, "st-johns");

        assertEquals(PendingDonationStatus.CONFIRMED, donation.getStatus());
        verify(inventoryService).record("st-johns", "O+", 1, InventoryAction.DONATED, "st-johns");
        assertThrows(ResponseStatusException.class, () -> service.confirmDonation(1L, "st-johns"));
        verify(inventoryService).record("st-johns", "O+", 1, InventoryAction.DONATED, "st-johns");
    }

    @Test
    void anotherHospitalCannotConfirmSubmission() {
        DonorRepository donorRepository = mock(DonorRepository.class);
        PendingDonationRepository pendingRepository = mock(PendingDonationRepository.class);
        BloodInventoryService inventoryService = mock(BloodInventoryService.class);
        PendingDonation donation = new PendingDonation(
                donor("St Johns", "st-johns"),
                "st-johns",
                "St Johns",
                "O+",
                LocalDateTime.now());
        when(pendingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        DonationService service = new DonationService(
                donorRepository,
                pendingRepository,
                HospitalDirectory.fromAccountsJson(ACCOUNTS_JSON, new ObjectMapper()),
                inventoryService);

        assertThrows(ResponseStatusException.class, () -> service.confirmDonation(1L, "manipal"));
        verify(inventoryService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void donorMustProvideHospitalAndValidBloodGroup() {
        DonationService service = new DonationService(
                mock(DonorRepository.class),
                mock(PendingDonationRepository.class),
                HospitalDirectory.fromDemoUsernames("victoria,st-johns,manipal,kims"),
                mock(BloodInventoryService.class));

        assertThrows(ResponseStatusException.class, () -> service.registerDonor(donor(" ", "st-johns")));
        assertThrows(ResponseStatusException.class, () -> {
            Donor donor = donor("St Johns", "st-johns");
            donor.setBloodGroup("invalid");
            service.registerDonor(donor);
        });
    }

    private Donor donor(String hospitalName, String hospitalUsername) {
        Donor donor = new Donor();
        donor.setName("Test Donor");
        donor.setBloodGroup("o+");
        donor.setCity("Test City");
        donor.setPhone("9632664222");
        donor.setHospitalName(hospitalName);
        donor.setHospitalUsername(hospitalUsername);
        return donor;
    }
}
