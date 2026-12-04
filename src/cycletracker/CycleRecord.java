package cycletracker;

import java.time.LocalDate;

public class CycleRecord {
    private final LocalDate startDate;
    private final int cycleLength;
    private final int periodDuration;
    private final String symptoms;
    private final boolean pregnant;

    public CycleRecord(LocalDate startDate, int cycleLength, int periodDuration, String symptoms) {
        this(startDate, cycleLength, periodDuration, symptoms, false);
    }

    public CycleRecord(LocalDate startDate, int cycleLength, int periodDuration, String symptoms, boolean pregnant) {
        this.startDate = startDate;
        this.cycleLength = cycleLength;
        this.periodDuration = periodDuration;
        this.symptoms = symptoms != null ? symptoms : "None";
        this.pregnant = pregnant;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public int getCycleLength() {
        return cycleLength;
    }

    public int getPeriodDuration() {
        return periodDuration;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public boolean isPregnant() {
        return pregnant;
    }

    public String toCsvRow() {
        return startDate + "," + cycleLength + "," + periodDuration + ","
                + symptoms.replace(",", ";") + "," + pregnant;
    }

    public static CycleRecord fromCsvRow(String row) {
        String[] parts = row.split(",", 5);
        LocalDate date = LocalDate.parse(parts[0].trim());
        int cycleLen = Integer.parseInt(parts[1].trim());
        int periodDur = Integer.parseInt(parts[2].trim());
        String symp = parts.length > 3 ? parts[3].trim() : "None";
        boolean isPregnant = parts.length > 4 && Boolean.parseBoolean(parts[4].trim());
        return new CycleRecord(date, cycleLen, periodDur, symp, isPregnant);
    }
}
