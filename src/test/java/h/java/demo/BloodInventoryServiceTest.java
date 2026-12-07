package h.java.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BloodInventoryServiceTest {
    @Mock
    private HospitalInventoryRepository inventoryRepository;

    @Mock
    private InventoryEntryRepository entryRepository;

    @InjectMocks
    private BloodInventoryService inventoryService;

    @Test
    void donatedBagsIncreaseAndReceivedBagsReduceHospitalStock() {
        HospitalInventory inventory = new HospitalInventory("victoria");
        when(inventoryRepository.findById("victoria")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.findByHospitalNameForUpdate("victoria")).thenReturn(Optional.of(inventory));
        when(entryRepository.save(any(InventoryEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        inventoryService.record("Victoria", "a+", 5, InventoryAction.DONATED, "victoria");
        InventoryEntry receivedEntry = inventoryService.record("VICTORIA", "A+", 2, InventoryAction.RECEIVED, "victoria");

        assertEquals(3, inventory.getAPositiveBags());
        assertEquals(3, inventory.getTotalBags());
        assertEquals(InventoryAction.RECEIVED, receivedEntry.getAction());
        assertEquals("victoria", receivedEntry.getHospitalName());
        assertEquals(2, receivedEntry.getBags());
        verify(inventoryRepository, org.mockito.Mockito.times(2)).save(inventory);
    }

    @Test
    void receivedBagsCannotExceedAvailableHospitalStock() {
        HospitalInventory inventory = new HospitalInventory("victoria");
        inventory.setBags("A-", 1);
        inventory.setTotalBags(1);
        when(inventoryRepository.findById("victoria")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.findByHospitalNameForUpdate("victoria")).thenReturn(Optional.of(inventory));

        assertThrows(ResponseStatusException.class,
                () -> inventoryService.record("victoria", "A-", 2, InventoryAction.RECEIVED, "victoria"));

        assertEquals(1, inventory.getANegativeBags());
        assertEquals(1, inventory.getTotalBags());
    }

    @Test
    void hospitalsKeepSeparateBloodBagCounts() {
        HospitalInventory victoria = new HospitalInventory("victoria");
        HospitalInventory north = new HospitalInventory("north");
        when(inventoryRepository.findById("victoria")).thenReturn(Optional.of(victoria));
        when(inventoryRepository.findById("north")).thenReturn(Optional.of(north));
        when(inventoryRepository.findByHospitalNameForUpdate("victoria")).thenReturn(Optional.of(victoria));
        when(inventoryRepository.findByHospitalNameForUpdate("north")).thenReturn(Optional.of(north));
        when(entryRepository.save(any(InventoryEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        inventoryService.record("victoria", "A+", 4, InventoryAction.DONATED, "victoria");
        inventoryService.record("north", "B+", 3, InventoryAction.DONATED, "north");

        assertEquals(4, victoria.getTotalBags());
        assertEquals(0, victoria.getBPositiveBags());
        assertEquals(3, north.getTotalBags());
        assertEquals(3, north.getBPositiveBags());
    }

    @Test
    void inventorySnapshotIncludesNamedHospitalColumnsAndTotal() {
        HospitalInventory inventory = new HospitalInventory("victoria");
        inventory.setBags("A+", 3);
        inventory.setBags("B+", 2);
        inventory.setTotalBags(5);
        when(inventoryRepository.findById("victoria")).thenReturn(Optional.of(inventory));
        when(entryRepository.findTop20ByHospitalNameOrderByRecordedAtDescIdDesc("victoria")).thenReturn(List.of());

        BloodInventoryService.InventorySnapshot snapshot = inventoryService.getInventory("Victoria");

        assertEquals("victoria", snapshot.hospitalName());
        assertEquals(3, snapshot.aPositiveBags());
        assertEquals(2, snapshot.bPositiveBags());
        assertEquals(5, snapshot.totalBags());
        assertEquals(8, snapshot.stocks().size());
        verify(entryRepository).findTop20ByHospitalNameOrderByRecordedAtDescIdDesc("victoria");
    }
}
