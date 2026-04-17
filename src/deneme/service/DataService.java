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
    private static final DateTimeFormatter ISO_DATE_TIME_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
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
        List<SemesterRecord> savedRecords = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(semestersDir, "*.json")) {
            for (Path semesterFilePath : stream) {
                try {
                    savedRecords.add(load(semesterFilePath));
                } catch (Exception ignored) {}
            }
        } catch (IOException ignored) {}
        savedRecords.sort((leftRecord, rightRecord) -> {
            LocalDateTime leftCreatedAt = leftRecord.getCreatedAt();
            LocalDateTime rightCreatedAt = rightRecord.getCreatedAt();
            return rightCreatedAt != null && leftCreatedAt != null ? rightCreatedAt.compareTo(leftCreatedAt) : 0;
        });
        return savedRecords;
    }

    public void delete(String recordId) {
        try {
            Path semesterFilePath = semestersDir.resolve(recordId + ".json");
            if (Files.exists(semesterFilePath)) Files.delete(semesterFilePath);
        } catch (IOException ignored) {}
    }

    /** Writes all saved semesters into a single JSON backup file. */
    public void writeFullBackup(Path path) throws IOException {
        SemesterBackupFile backup = new SemesterBackupFile();
        backup.schemaVersion = 1;
        for (SemesterRecord semesterRecord : listSavedSemesters()) {
            backup.semesters.add(toDto(semesterRecord));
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
        for (SemesterRecord existingRecord : listSavedSemesters()) {
            keyToId.put(semesterStudentKey(existingRecord), existingRecord.getId());
        }

        int added = 0;
        int updated = 0;
        for (SaveDataDto dto : backup.semesters) {
            if (dto == null) continue;
            if (dto.lessons == null) {
                dto.lessons = new ArrayList<>();
            }

            String recordKey = semesterStudentKey(dto);
            boolean backupIdExists = dto.id != null && !dto.id.isBlank()
                    && Files.exists(semestersDir.resolve(dto.id + ".json"));

            String targetId;
            if (keyToId.containsKey(recordKey)) {
                targetId = keyToId.get(recordKey);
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
        String normalizedSemesterName = dto.semesterName != null ? dto.semesterName.trim().toLowerCase(Locale.ROOT) : "";
        String normalizedStudentName = dto.studentName != null ? dto.studentName.trim().toLowerCase(Locale.ROOT) : "";
        String normalizedStudentSurname = dto.studentSurname != null ? dto.studentSurname.trim().toLowerCase(Locale.ROOT) : "";
        return normalizedSemesterName + "|" + normalizedStudentName + "|" + normalizedStudentSurname;
    }

    private static String semesterStudentKey(SemesterRecord record) {
        String normalizedSemesterName = record.getSemesterName() != null ? record.getSemesterName().trim().toLowerCase(Locale.ROOT) : "";
        String normalizedStudentName = record.getStudent().getName() != null ? record.getStudent().getName().trim().toLowerCase(Locale.ROOT) : "";
        String normalizedStudentSurname = record.getStudent().getSurname() != null ? record.getStudent().getSurname().trim().toLowerCase(Locale.ROOT) : "";
        return normalizedSemesterName + "|" + normalizedStudentName + "|" + normalizedStudentSurname;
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

    private SaveDataDto toDto(SemesterRecord record) {
        SaveDataDto dto = new SaveDataDto();
        dto.id = record.getId();
        dto.semesterName = record.getSemesterName();
        dto.studentName = record.getStudent().getName();
        dto.studentSurname = record.getStudent().getSurname();
        dto.studentGender = record.getStudent().getGender();
        dto.gpa = record.getGpa();
        dto.outOfHundred = record.getOutOfHundred();
        dto.createdAt = record.getCreatedAt() != null ? record.getCreatedAt().format(ISO_DATE_TIME_FORMAT) : null;
        if (record.getLessons() != null) {
            for (Lessons lesson : record.getLessons()) {
                SaveDataDto.LessonDto lessonDto = new SaveDataDto.LessonDto();
                lessonDto.name = lesson.getName();
                lessonDto.credits = lesson.getCredits();
                lessonDto.grade = lesson.getGrade();
                lessonDto.examCount = lesson.getExamCount();
                lessonDto.examWeightsSummary = lesson.getExamWeightsSummary();
                dto.lessons.add(lessonDto);
            }
        }
        return dto;
    }

    private SemesterRecord fromDto(SaveDataDto dto) {
        SemesterRecord record = new SemesterRecord();
        record.setId(dto.id);
        record.setSemesterName(dto.semesterName != null ? dto.semesterName : "");
        String studentName = dto.studentName != null ? dto.studentName : "";
        String studentSurname = dto.studentSurname != null ? dto.studentSurname : "";
        String studentGender = dto.studentGender != null ? dto.studentGender : "";
        record.setStudent(new Student(studentName, studentSurname, studentGender));
        record.setGpa(dto.gpa);
        record.setOutOfHundred(dto.outOfHundred);
        if (dto.createdAt != null) {
            try {
                record.setCreatedAt(LocalDateTime.parse(dto.createdAt, ISO_DATE_TIME_FORMAT));
            } catch (Exception ignored) {}
        }
        List<Lessons> parsedLessons = new ArrayList<>();
        if (dto.lessons != null) {
            for (SaveDataDto.LessonDto lessonDto : dto.lessons) {
                if (lessonDto == null) continue;
                Lessons lesson = new Lessons(lessonDto.name, lessonDto.credits, lessonDto.grade, lessonDto.examCount);
                if (lessonDto.examWeightsSummary != null && !lessonDto.examWeightsSummary.isEmpty()) {
                    lesson.setExamWeightsSummary(lessonDto.examWeightsSummary);
                }
                parsedLessons.add(lesson);
            }
        }
        record.setLessons(parsedLessons);
        return record;
    }
}
