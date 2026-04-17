package deneme.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Wrapper used to export/import all semesters in one file.
 */
public class SemesterBackupFile {
    public int schemaVersion = 1;
    public String exportedWith = "grade-calculator";
    public List<SaveDataDto> semesters = new ArrayList<>();
}
