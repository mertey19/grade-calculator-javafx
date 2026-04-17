package deneme.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

/** DTO used for JSON persistence on disk. */
public class SaveDataDto {
    public String id;
    public String semesterName;
    public String studentName;
    public String studentSurname;
    public String studentGender;
    public double gpa;
    public double outOfHundred;
    public String createdAt; // ISO string
    public List<LessonDto> lessons = new ArrayList<>();

    public static class LessonDto {
        public String name;
        public double credits;
        public double grade;
        @SerializedName("numOfExams")
        public double examCount;
        /** Human-readable exam weight summary; may be empty in legacy records. */
        public String examWeightsSummary;
    }
}
