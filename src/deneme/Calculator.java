package deneme;

import User.Lessons;

import java.util.List;

public class Calculator {
    public static double[] Calculate(List<Lessons> lessons)
    {
        double[] totalGrades = new double[2];
        String grade;
        double perHundred = 0;

        double totalGrade = 0;
        double credits = 0;

        for (Lessons lesson : lessons) {
            grade = calculateGrade(lesson.getGrade());
            perHundred += lesson.getGrade()* lesson.getCredits();
            if (grade.equals("A1")) {
                totalGrade += lesson.getCredits()*4;
            }else if (grade.equals("A2")) {
                totalGrade += lesson.getCredits()*3.75;
            }else if(grade.equals("A3")) {
                totalGrade += lesson.getCredits()*3.5;
            }else if(grade.equals("B1")) {
                totalGrade += lesson.getCredits()*3.25;
            }else if(grade.equals("B2")) {
                totalGrade += lesson.getCredits()*3.0;
            }else if(grade.equals("B3")) {
                totalGrade += lesson.getCredits()*2.75;
            }else if(grade.equals("C1")) {
                totalGrade += lesson.getCredits()*2.5;
            }else if(grade.equals("C2")) {
                totalGrade += lesson.getCredits()*2.25;
            }else if(grade.equals("C3")) {
                totalGrade += lesson.getCredits()*2.0;
            }else if(grade.equals("D")) {
                totalGrade += lesson.getCredits()*1.75;
            }else if(grade.equals("F")) {
                totalGrade += lesson.getCredits()*0;
            }
            credits += lesson.getCredits();


        }
        totalGrades[0] = totalGrade / credits;
        totalGrades[1] = perHundred / credits;



        return totalGrades;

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
