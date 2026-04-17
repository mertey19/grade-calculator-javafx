package deneme.model;

import User.Lessons;
import User.Student;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Saved semester snapshot with student, course results, and timestamps. */
public class SemesterRecord {
    private String id;
    private String semesterName;
    private Student student;
    private List<Lessons> lessons;
    private double gpa;
    private double outOfHundred;
    private LocalDateTime createdAt;

    public SemesterRecord(String semesterName, Student student, List<Lessons> lessons, double gpa, double outOfHundred) {
        this.id = java.util.UUID.randomUUID().toString();
        this.semesterName = semesterName;
        this.student = student;
        this.lessons = new ArrayList<>(lessons);
        this.gpa = gpa;
        this.outOfHundred = outOfHundred;
        this.createdAt = LocalDateTime.now();
    }

    public SemesterRecord() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public List<Lessons> getLessons() { return lessons; }
    public void setLessons(List<Lessons> lessons) { this.lessons = lessons; }
    public double getGpa() { return gpa; }
    public void setGpa(double gpa) { this.gpa = gpa; }
    public double getOutOfHundred() { return outOfHundred; }
    public void setOutOfHundred(double outOfHundred) { this.outOfHundred = outOfHundred; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
