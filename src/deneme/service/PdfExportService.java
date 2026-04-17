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
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 18, Font.BOLD);
    private static final Font HEADER_FONT = new Font(Font.HELVETICA, 12, Font.BOLD);
    private static final Font NORMAL_FONT = new Font(Font.HELVETICA, 10);

    public void export(Student student, List<Lessons> lessons, double gpa, double outOfHundred,
                       String semesterName, Path outputPath) throws IOException, DocumentException {
        Document doc = new Document(PageSize.A4);
        PdfWriter.getInstance(doc, new FileOutputStream(outputPath.toFile()));
        doc.open();

        doc.add(new Paragraph("Grade Summary", TITLE_FONT));
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Student: " + student.getName() + " " + student.getSurname() + "  |  Gender: " + student.getGender(), NORMAL_FONT));
        doc.add(new Paragraph("Semester: " + semesterName, NORMAL_FONT));
        doc.add(new Paragraph("Average (GPA): " + String.format("%.2f", gpa) + "  |  Out of 100: " + String.format("%.2f", outOfHundred), HEADER_FONT));
        doc.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{3.2f, 2.8f, 1f, 1.2f, 1f});
        table.addCell(new Phrase("Course", HEADER_FONT));
        table.addCell(new Phrase("Exam weights (%)", HEADER_FONT));
        table.addCell(new Phrase("Credit", HEADER_FONT));
        table.addCell(new Phrase("Score", HEADER_FONT));
        table.addCell(new Phrase("Letter", HEADER_FONT));
        for (Lessons l : lessons) {
            String w = l.getExamWeightsSummary();
            if (w == null || w.isBlank()) {
                w = "—";
            }
            table.addCell(new Phrase(l.getName(), NORMAL_FONT));
            table.addCell(new Phrase(w, new Font(Font.HELVETICA, 9)));
            table.addCell(new Phrase(String.valueOf((int) l.getCredits()), NORMAL_FONT));
            table.addCell(new Phrase(String.format("%.2f", l.getGrade()), NORMAL_FONT));
            table.addCell(new Phrase(Calculator.calculateGrade(l.getGrade()), NORMAL_FONT));
        }
        doc.add(table);
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Generated: " + java.time.LocalDateTime.now().format(FMT), new Font(Font.HELVETICA, 8, Font.ITALIC)));
        doc.close();
    }
}
