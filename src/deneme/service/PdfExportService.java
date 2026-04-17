package deneme.service;

import User.Lessons;
import User.Student;
import deneme.Calculator;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Exports semester results to a PDF document. */
public class PdfExportService {
    private static final DateTimeFormatter OUTPUT_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 18, Font.BOLD);
    private static final Font HEADER_FONT = new Font(Font.HELVETICA, 12, Font.BOLD);
    private static final Font NORMAL_FONT = new Font(Font.HELVETICA, 10);

    public void export(Student student, List<Lessons> lessons, double gpa, double outOfHundred,
                       String semesterName, Path outputPath) throws IOException, DocumentException {
        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, new FileOutputStream(outputPath.toFile()));
        document.open();

        document.add(new Paragraph("Grade Summary", TITLE_FONT));
        document.add(new Paragraph(" "));
        document.add(new Paragraph("Student: " + student.getName() + " " + student.getSurname() + "  |  Gender: " + student.getGender(), NORMAL_FONT));
        document.add(new Paragraph("Semester: " + semesterName, NORMAL_FONT));
        document.add(new Paragraph("Average (GPA): " + String.format("%.2f", gpa) + "  |  Out of 100: " + String.format("%.2f", outOfHundred), HEADER_FONT));
        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{3.2f, 2.8f, 1f, 1.2f, 1f});
        table.addCell(new Phrase("Course", HEADER_FONT));
        table.addCell(new Phrase("Exam weights (%)", HEADER_FONT));
        table.addCell(new Phrase("Credit", HEADER_FONT));
        table.addCell(new Phrase("Score", HEADER_FONT));
        table.addCell(new Phrase("Letter", HEADER_FONT));
        for (Lessons lesson : lessons) {
            String weightSummary = lesson.getExamWeightsSummary();
            if (weightSummary == null || weightSummary.isBlank()) {
                weightSummary = "—";
            }
            table.addCell(new Phrase(lesson.getName(), NORMAL_FONT));
            table.addCell(new Phrase(weightSummary, new Font(Font.HELVETICA, 9)));
            table.addCell(new Phrase(String.valueOf((int) lesson.getCredits()), NORMAL_FONT));
            table.addCell(new Phrase(String.format("%.2f", lesson.getGrade()), NORMAL_FONT));
            table.addCell(new Phrase(Calculator.calculateGrade(lesson.getGrade()), NORMAL_FONT));
        }
        document.add(table);
        document.add(new Paragraph(" "));
        document.add(new Paragraph("Generated: " + java.time.LocalDateTime.now().format(OUTPUT_TIMESTAMP_FORMAT), new Font(Font.HELVETICA, 8, Font.ITALIC)));
        document.close();
    }
}
