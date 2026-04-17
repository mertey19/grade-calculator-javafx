package deneme.service;

import User.Lessons;
import User.Student;
import deneme.model.SaveDataDto;
import deneme.model.SemesterBackupFile;
import deneme.model.SemesterRecord;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Handles semester persistence, listing, and backup operations. */
public class DataService {
    private static final String DATA_DIR = "grade-calculator-data";
    private static final String SEMESTERS_DIR = "semesters";
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Path baseDir;
    private final Path semestersDir;

    public DataService() {
        baseDir = Path.of(System.getProperty("user.home"), DATA_DIR);
        semestersDir = baseDir.resolve(SEMESTERS_DIR);
        try {
            Files.createDirectories(semestersDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create data directory: " + baseDir, e);
        }
    }

    public void save(SemesterRecord record) throws IOException {
        SaveDataDto dto = toDto(record);
        Path file = semestersDir.resolve(record.getId() + ".json");
        Files.writeString(file, gson.toJson(dto), StandardCharsets.UTF_8);
    }

    public SemesterRecord load(Path file) throws IOException {
        String json = Files.readString(file, StandardCharsets.UTF_8);
        SaveDataDto dto = gson.fromJson(json, SaveDataDto.class);
        return fromDto(dto);
    }

    public List<SemesterRecord> listSavedSemesters() {
        List<SemesterRecord> list = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(semestersDir, "*.json")) {
            for (Path p : stream) {
                try {
                    list.add(load(p));
                } catch (Exception ignored) {}
            }
        } catch (IOException ignored) {}
        list.sort((a, b) -> {
            LocalDateTime ta = a.getCreatedAt();
            LocalDateTime tb = b.getCreatedAt();
            return tb != null && ta != null ? tb.compareTo(ta) : 0;
        });
        return list;
    }

    public void delete(String id) {
        try {
            Path p = semestersDir.resolve(id + ".json");
            if (Files.exists(p)) Files.delete(p);
        } catch (IOException ignored) {}
    }

    /** Writes all saved semesters into a single JSON backup file. */
    public void writeFullBackup(Path path) throws IOException {
        SemesterBackupFile backup = new SemesterBackupFile();
        backup.schemaVersion = 1;
        for (SemesterRecord r : listSavedSemesters()) {
            backup.semesters.add(toDto(r));
        }
        Files.writeString(path, gson.toJson(backup), StandardCharsets.UTF_8);
    }

    /**
     * Imports a backup by merging records.
     * If semester+student or record ID matches, the record is updated; otherwise a new one is created.
     */
    public ImportStats importFullBackup(Path path) throws IOException {
        String json = Files.readString(path, StandardCharsets.UTF_8);
        SemesterBackupFile backup = gson.fromJson(json, SemesterBackupFile.class);
        if (backup == null || backup.semesters == null) {
            throw new IOException("Invalid or empty backup file.");
        }
        Map<String, String> keyToId = new HashMap<>();
        for (SemesterRecord r : listSavedSemesters()) {
            keyToId.put(semesterStudentKey(r), r.getId());
        }

        int added = 0;
        int updated = 0;
        for (SaveDataDto dto : backup.semesters) {
            if (dto == null) continue;
            if (dto.lessons == null) {
                dto.lessons = new ArrayList<>();
            }

            String key = semesterStudentKey(dto);
            boolean backupIdExists = dto.id != null && !dto.id.isBlank()
                    && Files.exists(semestersDir.resolve(dto.id + ".json"));

            String targetId;
            if (keyToId.containsKey(key)) {
                targetId = keyToId.get(key);
                updated++;
            } else if (backupIdExists) {
                targetId = dto.id;
                updated++;
            } else {
                if (dto.id != null && !dto.id.isBlank()) {
                    targetId = dto.id;
                } else {
                    targetId = UUID.randomUUID().toString();
                }
                added++;
            }

            dto.id = targetId;
            save(fromDto(dto));
            keyToId.put(semesterStudentKey(dto), targetId);
        }
        return new ImportStats(added, updated);
    }

    /** Builds a normalized key from semester + student name to detect duplicates reliably. */
    private static String semesterStudentKey(SaveDataDto dto) {
        String sem = dto.semesterName != null ? dto.semesterName.trim().toLowerCase(Locale.ROOT) : "";
        String n = dto.studentName != null ? dto.studentName.trim().toLowerCase(Locale.ROOT) : "";
        String s = dto.studentSurname != null ? dto.studentSurname.trim().toLowerCase(Locale.ROOT) : "";
        return sem + "|" + n + "|" + s;
    }

    private static String semesterStudentKey(SemesterRecord r) {
        String sem = r.getSemesterName() != null ? r.getSemesterName().trim().toLowerCase(Locale.ROOT) : "";
        String n = r.getStudent().getName() != null ? r.getStudent().getName().trim().toLowerCase(Locale.ROOT) : "";
        String s = r.getStudent().getSurname() != null ? r.getStudent().getSurname().trim().toLowerCase(Locale.ROOT) : "";
        return sem + "|" + n + "|" + s;
    }

    public static final class ImportStats {
        public final int added;
        public final int updated;

        public ImportStats(int added, int updated) {
            this.added = added;
            this.updated = updated;
        }

        public String summaryMessage() {
            return String.format(Locale.ROOT, "Added: %d, updated: %d", added, updated);
        }
    }

    private SaveDataDto toDto(SemesterRecord r) {
        SaveDataDto dto = new SaveDataDto();
        dto.id = r.getId();
        dto.semesterName = r.getSemesterName();
        dto.studentName = r.getStudent().getName();
        dto.studentSurname = r.getStudent().getSurname();
        dto.studentGender = r.getStudent().getGender();
        dto.gpa = r.getGpa();
        dto.outOfHundred = r.getOutOfHundred();
        dto.createdAt = r.getCreatedAt() != null ? r.getCreatedAt().format(ISO) : null;
        if (r.getLessons() != null) {
            for (Lessons l : r.getLessons()) {
                SaveDataDto.LessonDto ld = new SaveDataDto.LessonDto();
                ld.name = l.getName();
                ld.credits = l.getCredits();
                ld.grade = l.getGrade();
                ld.numOfExams = l.getNumOfExams();
                ld.examWeightsSummary = l.getExamWeightsSummary();
                dto.lessons.add(ld);
            }
        }
        return dto;
    }

    private SemesterRecord fromDto(SaveDataDto dto) {
        SemesterRecord r = new SemesterRecord();
        r.setId(dto.id);
        r.setSemesterName(dto.semesterName != null ? dto.semesterName : "");
        String sn = dto.studentName != null ? dto.studentName : "";
        String ss = dto.studentSurname != null ? dto.studentSurname : "";
        String sg = dto.studentGender != null ? dto.studentGender : "";
        r.setStudent(new Student(sn, ss, sg));
        r.setGpa(dto.gpa);
        r.setOutOfHundred(dto.outOfHundred);
        if (dto.createdAt != null) {
            try {
                r.setCreatedAt(LocalDateTime.parse(dto.createdAt, ISO));
            } catch (Exception ignored) {}
        }
        List<Lessons> lessons = new ArrayList<>();
        if (dto.lessons != null) {
            for (SaveDataDto.LessonDto ld : dto.lessons) {
                if (ld == null) continue;
                Lessons les = new Lessons(ld.name, ld.credits, ld.grade, ld.numOfExams);
                if (ld.examWeightsSummary != null && !ld.examWeightsSummary.isEmpty()) {
                    les.setExamWeightsSummary(ld.examWeightsSummary);
                }
                lessons.add(les);
            }
        }
        r.setLessons(lessons);
        return r;
    }
}
