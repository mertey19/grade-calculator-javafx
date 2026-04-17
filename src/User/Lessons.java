package User;

public class Lessons {
    private String name;
    private double credits;
    private double grade;
    private double examCount;
    /** Example: "30% · 30% · 40%" — shown in UI/PDF and persisted with the record. */
    private String examWeightsSummary = "";

    public Lessons(String name, double credits, double grade, double examCount) {
        this.name = name;
        this.credits = credits;
        this.grade = grade;
        this.examCount = examCount;

    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getGrade() {
        return grade;
    }

    public double getNumOfExams() {
        return examCount;
    }

    public void setNumOfExams(double numOfExams) {
        this.examCount = numOfExams;
    }

    public double getExamCount() {
        return examCount;
    }

    public void setExamCount(double examCount) {
        this.examCount = examCount;
    }

    public void setGrade(double grade) {
        this.grade = grade;
    }

    public double getCredits() {
        return credits;
    }

    public void setCredits(double credits) {
        this.credits = credits;
    }

    public String getExamWeightsSummary() {
        return examWeightsSummary != null ? examWeightsSummary : "";
    }

    public void setExamWeightsSummary(String examWeightsSummary) {
        this.examWeightsSummary = examWeightsSummary != null ? examWeightsSummary : "";
    }
}
