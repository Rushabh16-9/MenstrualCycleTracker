package cycletracker;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class CycleCalculator {

    private static final int MIN_NORMAL_CYCLE_DAYS = 21;
    private static final int MAX_NORMAL_CYCLE_DAYS = 35;
    private static final int MIN_NORMAL_PERIOD_DAYS = 2;
    private static final int MAX_NORMAL_PERIOD_DAYS = 7;
    private static final int MAX_NORMAL_VARIATION_DAYS = 7;
    private static final int GESTATION_DAYS = 280; // 40 weeks from LMP

    public static class HealthAssessment {
        public final boolean isNormal;
        public final String summaryTitle;
        public final String details;

        public HealthAssessment(boolean isNormal, String summaryTitle, String details) {
            this.isNormal = isNormal;
            this.summaryTitle = summaryTitle;
            this.details = details;
        }
    }

    public static LocalDate predictNextPeriod(LocalDate startDate, int cycleLength) {
        return startDate.plusDays(cycleLength);
    }

    public static LocalDate predictOvulation(LocalDate nextPeriod) {
        return nextPeriod.minusDays(14);
    }

    public static LocalDate getFertileWindowStart(LocalDate ovulation) {
        return ovulation.minusDays(5);
    }

    public static LocalDate getFertileWindowEnd(LocalDate ovulation) {
        return ovulation.plusDays(1);
    }

    public static long getCurrentCycleDay(LocalDate startDate) {
        long days = ChronoUnit.DAYS.between(startDate, LocalDate.now()) + 1;
        return Math.max(1, days);
    }

    public static String getCurrentPhase(LocalDate startDate, int cycleLength, int periodDuration) {
        long rawDay = ChronoUnit.DAYS.between(startDate, LocalDate.now()) + 1;
        if (rawDay < 1) {
            return "Upcoming (starts in " + Math.abs(rawDay - 1) + " days)";
        }
        if (rawDay <= periodDuration) {
            return "Menstrual Phase (Period)";
        }
        if (rawDay > cycleLength) {
            return "Late / Overdue";
        }
        int ovulationDay = Math.max(periodDuration + 1, cycleLength - 14);
        if (rawDay >= ovulationDay - 5 && rawDay <= ovulationDay + 1) {
            if (rawDay == ovulationDay) {
                return "Ovulation Day (Peak Fertility)";
            }
            return "Ovulation / Fertile Window";
        }
        if (rawDay < ovulationDay - 5) {
            return "Follicular Phase";
        }
        return "Luteal Phase";
    }

    public static LocalDate predictDueDate(LocalDate lmpDate) {
        return lmpDate.plusDays(GESTATION_DAYS);
    }

    public static long getGestationalDays(LocalDate lmpDate) {
        return Math.max(0, ChronoUnit.DAYS.between(lmpDate, LocalDate.now()));
    }

    public static String getGestationalAgeText(LocalDate lmpDate) {
        long totalDays = ChronoUnit.DAYS.between(lmpDate, LocalDate.now());
        if (totalDays < 0) {
            return "Starts in " + Math.abs(totalDays) + " days";
        }
        long weeks = totalDays / 7;
        long days = totalDays % 7;
        return "Week " + weeks + ", Day " + days;
    }

    public static String getTrimester(LocalDate lmpDate) {
        long weeks = getGestationalDays(lmpDate) / 7;
        if (weeks < 13) {
            return "1st Trimester (Weeks 1-12)";
        }
        if (weeks < 27) {
            return "2nd Trimester (Weeks 13-26)";
        }
        if (weeks <= 42) {
            return "3rd Trimester (Weeks 27-40)";
        }
        return "Post-Term (Consult Doctor)";
    }

    public static long getDaysRemainingToDueDate(LocalDate lmpDate) {
        return ChronoUnit.DAYS.between(LocalDate.now(), predictDueDate(lmpDate));
    }

    public static String getWeeklyPregnancyTip(long weeks) {
        if (weeks < 4) {
            return "Early 1st Trimester: Start or continue prenatal vitamins with folic acid (400 mcg), stay hydrated, and schedule your first doctor visit.";
        }
        if (weeks <= 8) {
            return "1st Trimester (Weeks 4-8): Morning sickness and fatigue are common. Eat small, frequent meals and avoid unprescribed medications.";
        }
        if (weeks <= 12) {
            return "Late 1st Trimester (Weeks 9-12): Your first ultrasound and routine blood screening are typically done around now.";
        }
        if (weeks <= 20) {
            return "2nd Trimester (Weeks 13-20): Energy often improves. Focus on iron- and calcium-rich foods; an anatomy scan is usually scheduled around week 18-20.";
        }
        if (weeks <= 26) {
            return "Late 2nd Trimester (Weeks 21-26): Baby movements become more noticeable. Glucose screening is typically done between weeks 24-28.";
        }
        if (weeks <= 34) {
            return "3rd Trimester (Weeks 27-34): Monitor fetal kick counts daily, rest on your side, and keep up with bi-weekly prenatal checkups.";
        }
        if (weeks <= 40) {
            return "Final Stretch (Weeks 35-40): Pack your hospital bag, finalize your birth plan, and contact your doctor if contractions become regular.";
        }
        return "Post-Term (40+ weeks): Follow up closely with your OB-GYN for monitoring and next steps.";
    }

    public static String getDietSuggestion(CycleRecord latest) {
        if (latest == null) {
            return "General Balanced Diet:\n"
                    + "- Eat leafy greens (spinach, fenugreek), lentils, whole grains, and fresh fruits daily.\n"
                    + "- Drink 8-10 glasses of water and include nuts or seeds for healthy fats.\n"
                    + "- Log your cycle or pregnancy details on the first tab for tailored food tips.";
        }

        String symptoms = latest.getSymptoms() != null ? latest.getSymptoms().toLowerCase() : "";

        if (latest.isPregnant()) {
            return "Prenatal Nutrition Plan:\n"
                    + "- Folate & Iron: Spinach, lentils (dal), chickpeas, beetroot, dates, and fortified grains.\n"
                    + "- Calcium & Protein: Milk, curd/yogurt, paneer, eggs, and soaked almonds.\n"
                    + "- Hydration & Nausea Care: Drink 8-10 glasses of water; eat small, frequent meals (toast, bananas, ginger tea) if feeling nauseous.\n"
                    + "- Avoid raw/undercooked foods, unpasteurized dairy, and excess caffeine.";
        }

        String phase = getCurrentPhase(latest.getStartDate(), latest.getCycleLength(), latest.getPeriodDuration());
        if (phase.contains("Menstrual") || symptoms.contains("heavy") || symptoms.contains("cramp")) {
            return "Menstrual & Cramp-Relief Diet:\n"
                    + "- Iron-Rich Foods: Spinach, beetroot, dates, jaggery, pomegranate, and lentils to replenish blood loss.\n"
                    + "- Vitamin C: Oranges, amla, or lemon water to help your body absorb iron.\n"
                    + "- Soothing Warmth: Warm water, ginger or chamomile tea, and light home-cooked meals.\n"
                    + "- Limit very salty, fried, or sugary foods that can worsen cramps and bloating.";
        }

        if (phase.contains("Follicular") || phase.contains("Ovulation")) {
            return "Follicular & Ovulation Nutrition:\n"
                    + "- Fresh & Light Foods: Salads, broccoli, berries, citrus fruits, and whole grains.\n"
                    + "- Protein & Healthy Fats: Dal, tofu/paneer, eggs, walnuts, and flaxseeds.\n"
                    + "- Stay well hydrated to support energy and hormone balance.";
        }

        return "Luteal / Pre-Menstrual Diet:\n"
                + "- Magnesium & Vitamin B6: Bananas, oats, pumpkin seeds, and a small piece of dark chocolate for mood and fatigue.\n"
                + "- Complex Carbs: Brown rice, whole-wheat roti, and sweet potatoes to keep energy steady.\n"
                + "- Reduce caffeine and excess salt to help prevent bloating and irritability.";
    }

    public static HealthAssessment evaluateCycleHealth(CycleRecord current, List<CycleRecord> history) {
        String symptoms = current.getSymptoms() != null ? current.getSymptoms().toLowerCase() : "";

        if (current.isPregnant()) {
            if (symptoms.contains("severe") || symptoms.contains("heavy")) {
                return new HealthAssessment(
                        false,
                        "Pregnancy Care Alert: Seek Medical Advice",
                        "Reported symptom (" + current.getSymptoms() + ") during pregnancy should be evaluated promptly by a doctor or OB-GYN."
                );
            }
            String details = "Regular period and ovulation predictions are paused during pregnancy. "
                    + "Your estimated due date is calculated as 40 weeks (280 days) from your Last Menstrual Period. "
                    + "Keep up with regular prenatal checkups.";
            return new HealthAssessment(true, "Pregnancy Mode Active: Prenatal Tracking", details);
        }

        List<String> concerns = new ArrayList<>();

        int cycleLen = current.getCycleLength();
        if (cycleLen < MIN_NORMAL_CYCLE_DAYS || cycleLen > MAX_NORMAL_CYCLE_DAYS) {
            concerns.add("Cycle length of " + cycleLen + " days is outside the typical 21-35 day range.");
        }

        int periodDur = current.getPeriodDuration();
        if (periodDur < MIN_NORMAL_PERIOD_DAYS || periodDur > MAX_NORMAL_PERIOD_DAYS) {
            concerns.add("Period duration of " + periodDur + " days is outside the typical 2-7 day range.");
        }

        if (symptoms.contains("severe") || symptoms.contains("heavy")) {
            concerns.add("Reported symptoms (" + current.getSymptoms() + ") may warrant closer monitoring.");
        }

        if (history != null) {
            int minLen = Integer.MAX_VALUE;
            int maxLen = Integer.MIN_VALUE;
            int regularCount = 0;
            for (CycleRecord r : history) {
                if (!r.isPregnant()) {
                    minLen = Math.min(minLen, r.getCycleLength());
                    maxLen = Math.max(maxLen, r.getCycleLength());
                    regularCount++;
                }
            }
            if (regularCount >= 2) {
                int variation = maxLen - minLen;
                if (variation > MAX_NORMAL_VARIATION_DAYS) {
                    concerns.add("Cycle length varies by " + variation + " days across logged records (more than 7 days).");
                }
            }
        }

        long daysSinceStart = ChronoUnit.DAYS.between(current.getStartDate(), LocalDate.now()) + 1;
        String overdueNote = daysSinceStart > cycleLen + 7
                ? " Your period appears more than 7 days overdue; if pregnancy is possible, consider taking a test or enabling Pregnancy Mode."
                : "";

        if (concerns.isEmpty()) {
            String details = "Your cycle length (" + cycleLen + " days) and period duration ("
                    + periodDur + " days) fall within normal healthy ranges (21-35 day cycle, 2-7 day period)."
                    + overdueNote;
            return new HealthAssessment(true, "Cycle Health Check: Normal & Regular", details);
        }

        String details = String.join(" ", concerns) + overdueNote
                + " Consider continuing to log your cycles and consulting a healthcare professional if irregularities persist.";
        return new HealthAssessment(false, "Cycle Health Check: Potential Irregularity Noted", details);
    }
}
