package h.java.demo;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "hospital_inventory_entries")
public class InventoryEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hospital_name", nullable = false, length = 255)
    private String hospitalName;

    @Column(name = "blood_group", nullable = false, length = 3)
    private String bloodGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InventoryAction action;

    @Column(name = "bags", nullable = false)
    private int bags;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    @Column(name = "recorded_by", nullable = false)
    private String recordedBy;

    protected InventoryEntry() {}

    public InventoryEntry(String hospitalName, String bloodGroup, InventoryAction action, int bags, LocalDateTime recordedAt, String recordedBy) {
        this.hospitalName = hospitalName;
        this.bloodGroup = bloodGroup;
        this.action = action;
        this.bags = bags;
        this.recordedAt = recordedAt;
        this.recordedBy = recordedBy;
    }

    public Long getId() { return id; }
    public String getHospitalName() { return hospitalName; }
    public String getBloodGroup() { return bloodGroup; }
    public InventoryAction getAction() { return action; }
    public int getBags() { return bags; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public String getRecordedBy() { return recordedBy; }
}

