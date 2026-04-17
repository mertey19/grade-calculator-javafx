package deneme.service;

import User.Lessons;
import deneme.model.SemesterRecord;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Utility methods for deriving simple insights from saved records. */
public class StatisticsHelper {

    /** Returns top courses ordered by score descending. */
    public static List<Lessons> topLessons(List<Lessons> lessons, int limit) {
        return lessons.stream()
                .sorted(Comparator.comparingDouble(Lessons::getGrade).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    /** Returns the most recent previous semester average (if any). */
    public static Double previousAverage(List<SemesterRecord> allRecords, String currentId) {
        List<SemesterRecord> previousRecords = allRecords.stream()
                .filter(record -> !record.getId().equals(currentId))
                .sorted((leftRecord, rightRecord) -> {
                    var leftCreatedAt = leftRecord.getCreatedAt();
                    var rightCreatedAt = rightRecord.getCreatedAt();
                    return (leftCreatedAt != null && rightCreatedAt != null) ? rightCreatedAt.compareTo(leftCreatedAt) : 0;
                })
                .limit(1)
                .collect(Collectors.toList());
        return previousRecords.isEmpty() ? null : previousRecords.get(0).getOutOfHundred();
    }

    /** Builds user-facing trend text for current vs previous average. */
    public static String changeText(double current, Double previous) {
        if (previous == null) return "First record.";
        double diff = current - previous;
        if (Math.abs(diff) < 0.01) return "Same as the previous semester.";
        if (diff > 0) return String.format("Up by +%.2f compared to the previous semester.", diff);
        return String.format("Down by %.2f compared to the previous semester.", diff);
    }
}
