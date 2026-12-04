package cycletracker;

import java.time.LocalDate;

public class PregnancyCheckup {
    private final int id;
    private final int userId;
    private final LocalDate date;
    private final int week;
    private final String weightKg;
    private final String notes;

    public PregnancyCheckup(int id, int userId, LocalDate date, int week, String weightKg, String notes) {
        this.id = id;
        this.userId = userId;
        this.date = date;
        this.week = week;
        this.weightKg = weightKg != null ? weightKg : "";
        this.notes = notes != null ? notes : "";
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getWeek() {
        return week;
    }

    public String getWeightKg() {
        return weightKg;
    }

    public String getNotes() {
        return notes;
    }
}
