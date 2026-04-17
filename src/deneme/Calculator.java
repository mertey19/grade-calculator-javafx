package deneme;

import User.Lessons;

import java.util.List;

public class Calculator {
    public static double[] calculateTotals(List<Lessons> lessons) {
        double[] results = new double[2];
        double weightedGradePoints = 0;
        double weightedHundredScaleTotal = 0;
        double totalCredits = 0;

        for (Lessons lesson : lessons) {
            String letterGrade = calculateGrade(lesson.getGrade());
            weightedHundredScaleTotal += lesson.getGrade() * lesson.getCredits();
            weightedGradePoints += lesson.getCredits() * gradePointFor(letterGrade);
            totalCredits += lesson.getCredits();
        }

        results[0] = weightedGradePoints / totalCredits;
        results[1] = weightedHundredScaleTotal / totalCredits;
        return results;
    }

    private static double gradePointFor(String letterGrade) {
        return switch (letterGrade) {
            case "A1" -> 4.0;
            case "A2" -> 3.75;
            case "A3" -> 3.5;
            case "B1" -> 3.25;
            case "B2" -> 3.0;
            case "B3" -> 2.75;
            case "C1" -> 2.5;
            case "C2" -> 2.25;
            case "C3" -> 2.0;
            case "D" -> 1.75;
            default -> 0.0;
        };
    }

    /**
     * Backward-compatible wrapper kept for older call sites.
     */
    public static double[] Calculate(List<Lessons> lessons) {
        return calculateTotals(lessons);
    }

    public static String calculateGrade(double numericGrade) {
        if (numericGrade >= 95 && numericGrade <= 100) {
            return "A1";
        }
        else if (numericGrade >= 90 && numericGrade < 95) {
            return "A2";
        }
        else if (numericGrade >= 85 && numericGrade < 90) {
            return "A3";
        }else if (numericGrade >= 80 && numericGrade < 85) {
            return "B1";
        }
        else if (numericGrade >= 75 && numericGrade < 80) {
            return "B2";
        }else if (numericGrade >= 70 && numericGrade < 75) {
            return "B3";
        }else if(numericGrade >= 65 && numericGrade < 70) {
            return "C1";
        }else if (numericGrade >= 60 && numericGrade < 65){
            return "C2";
        }else if (numericGrade >= 55 && numericGrade < 60) {
            return "C3";
        }else if (numericGrade >= 50 && numericGrade < 55) {
            return "D";
        }
        else  {
            return "F";
        }

    }





}
