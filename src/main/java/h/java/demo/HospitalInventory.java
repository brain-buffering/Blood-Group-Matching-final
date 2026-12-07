package h.java.demo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "hospital_inventory")
public class HospitalInventory {
    @Id
    @Column(name = "hospital_name", nullable = false, length = 255)
    private String hospitalName;

    @Column(name = "a_positive_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int aPositiveBags;

    @Column(name = "a_negative_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int aNegativeBags;

    @Column(name = "b_positive_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int bPositiveBags;

    @Column(name = "b_negative_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int bNegativeBags;

    @Column(name = "o_positive_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int oPositiveBags;

    @Column(name = "o_negative_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int oNegativeBags;

    @Column(name = "ab_positive_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int abPositiveBags;

    @Column(name = "ab_negative_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int abNegativeBags;

    @Column(name = "total_bags", nullable = false, columnDefinition = "integer not null default 0")
    private int totalBags;

    protected HospitalInventory() {}

    public HospitalInventory(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public String getHospitalName() { return hospitalName; }
    public int getAPositiveBags() { return aPositiveBags; }
    public int getANegativeBags() { return aNegativeBags; }
    public int getBPositiveBags() { return bPositiveBags; }
    public int getBNegativeBags() { return bNegativeBags; }
    public int getOPositiveBags() { return oPositiveBags; }
    public int getONegativeBags() { return oNegativeBags; }
    public int getABPositiveBags() { return abPositiveBags; }
    public int getABNegativeBags() { return abNegativeBags; }
    public int getTotalBags() { return totalBags; }
    public void setTotalBags(int totalBags) { this.totalBags = totalBags; }

    public int getBags(String bloodGroup) {
        return switch (bloodGroup) {
            case "A+" -> aPositiveBags;
            case "A-" -> aNegativeBags;
            case "B+" -> bPositiveBags;
            case "B-" -> bNegativeBags;
            case "O+" -> oPositiveBags;
            case "O-" -> oNegativeBags;
            case "AB+" -> abPositiveBags;
            case "AB-" -> abNegativeBags;
            default -> throw new IllegalArgumentException("Unsupported blood group: " + bloodGroup);
        };
    }

    public void setBags(String bloodGroup, int bags) {
        switch (bloodGroup) {
            case "A+" -> aPositiveBags = bags;
            case "A-" -> aNegativeBags = bags;
            case "B+" -> bPositiveBags = bags;
            case "B-" -> bNegativeBags = bags;
            case "O+" -> oPositiveBags = bags;
            case "O-" -> oNegativeBags = bags;
            case "AB+" -> abPositiveBags = bags;
            case "AB-" -> abNegativeBags = bags;
            default -> throw new IllegalArgumentException("Unsupported blood group: " + bloodGroup);
        }
    }
}
