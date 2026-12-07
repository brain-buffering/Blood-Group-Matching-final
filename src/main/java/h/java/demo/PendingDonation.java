package h.java.demo;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pending_donations")
public class PendingDonation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @Column(name = "hospital_username", length = 255)
    private String hospitalUsername;

    @Column(name = "hospital_name", nullable = false, length = 200)
    private String hospitalName;

    @Column(name = "blood_group", nullable = false, length = 3)
    private String bloodGroup;

    @Enumerated(EnumType.STRING)
    @Column(name = "donation_status", nullable = false, length = 16)
    private PendingDonationStatus status;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "confirmed_by", length = 255)
    private String confirmedBy;

    protected PendingDonation() {}

    public PendingDonation(Donor donor, String hospitalUsername, String hospitalName, String bloodGroup, LocalDateTime submittedAt) {
        this.donor = donor;
        this.hospitalUsername = hospitalUsername;
        this.hospitalName = hospitalName;
        this.bloodGroup = bloodGroup;
        this.status = PendingDonationStatus.PENDING;
        this.submittedAt = submittedAt;
    }

    public Long getId() { return id; }
    public Donor getDonor() { return donor; }
    public String getHospitalUsername() { return hospitalUsername; }
    public String getHospitalName() { return hospitalName; }
    public String getBloodGroup() { return bloodGroup; }
    public PendingDonationStatus getStatus() { return status; }
    public void setStatus(PendingDonationStatus status) { this.status = status; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }
}
