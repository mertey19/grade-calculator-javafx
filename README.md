# Grade Calculator (JavaFX)

A JavaFX desktop application for calculating course averages, GPA, and semester results with modern UI themes and backup support.

## Features

- Fully JavaFX-based interface
- Multi-theme support (Dark, Light, Blue)
- Weighted exam inputs per course (e.g. 30/30/40)
- GPA and 100-point scale calculations
- Responsive layouts for narrow and wide windows
- Semester history with search and sorting
- Full JSON backup export/import with merge logic
- PDF export and print support

## Tech Stack

- Java 17+
- JavaFX
- Maven
- Gson (JSON serialization)
- OpenPDF (PDF export)

## Run

1. Open the project as a Maven project.
2. Use JDK 17 or newer.
3. Run with:

```bash
mvn compile javafx:run
```

If Maven is not available in your PATH, run from your IDE Maven tool window or configure Maven locally first.

## Data Storage

Saved semester files are stored in:

`%USERPROFILE%\grade-calculator-data\semesters\`

## Project Structure

- `src/deneme/GradeCalculatorApp.java` - Main JavaFX application and screens
- `src/deneme/service/DataService.java` - Save/load/backup logic
- `src/deneme/service/PdfExportService.java` - PDF generation
- `src/deneme/Calculator.java` - Grade and GPA calculations

