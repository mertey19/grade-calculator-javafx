package deneme;

import User.Lessons;
import User.Student;
import deneme.model.SemesterRecord;
import deneme.service.DataService;
import deneme.service.StatisticsHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.OverrunStyle;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class GradeCalculatorApp extends Application {

    private static final int MIN_LESSONS = 2;
    private static final int MAX_LESSONS = 30;
    private static final int MIN_CREDIT = 1;
    private static final int MAX_CREDIT = 10;
    private static final int MAX_LESSON_NAME_LENGTH = 8;
    private static final int MIN_EXAMS = 2;
    private static final int MAX_EXAMS = 3;
    /** Use two-column layout once the window is wide enough. */
    private static final double WIDE_LAYOUT_MIN_WIDTH = 700;

    private static final String IC_OPEN = "\uD83D\uDCC2";
    private static final String IC_NEW = "\u2795";
    private static final String IC_DELETE = "\uD83D\uDDD1";
    private static final String IC_SAVE = "\uD83D\uDCBE";
    private static final String IC_PDF = "\uD83D\uDCC4";
    private static final String IC_PRINT = "\uD83D\uDDA8";
    private static final String IC_BACK = "\u2190";
    private static final String IC_NEXT = "\u2192";
    private static final String IC_CHART = "\uD83D\uDCCA";
    private static final String IC_LIST = "\uD83D\uDCDA";

    private final StackPane root = new StackPane();
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private Stage stage;
    private Scene scene;
    private AppTheme currentTheme = AppTheme.DARK;
    private final DataService dataService = new DataService();
    // Load PDF exporter lazily via reflection to avoid classpath startup failures.

    private Student student;
    private String currentSemesterName = "";
    private final List<Lessons> lessonsList = new ArrayList<>();

    private TextField nameField;
    private TextField surnameField;
    private TextField numberOfLessonsField;
    private ToggleGroup genderGroup;

    private final List<TextField> lessonNameFields = new ArrayList<>();
    private final List<TextField> creditFields = new ArrayList<>();
    private final List<TextField> examCountFields = new ArrayList<>();
    private final Map<String, List<TextField>> lessonExamFields = new HashMap<>();
    /** Weight input fields per lesson (percentage values). */
    private final Map<String, List<TextField>> lessonWeightFields = new HashMap<>();

    /** Scene width listener for responsive relayout; cleared on screen switch. */
    private ChangeListener<Number> sceneWidthLayoutListener;

    @Override
    public void start(Stage primaryStage) {
        try {
            stage = primaryStage;
            applyTheme();
            root.getStyleClass().add("root");
            root.setMinSize(560, 600);

            showHomeScreen();
            scene = new Scene(root, 720, 680);
            scene.setFill(Color.TRANSPARENT);
            stage.setScene(scene);
            stage.setTitle(AppInfo.NAME + " — " + AppInfo.VERSION);
            stage.setResizable(true);
            stage.setMinWidth(560);
            stage.setMinHeight(600);
            stage.centerOnScreen();

            registerShortcuts();
            stage.show();
        } catch (Exception e) {
            // Keep full stack trace visible in terminal for debugging.
            e.printStackTrace();
            throw e;
        }
    }

    private void applyTheme() {
        root.getStylesheets().clear();
        String cssFile = currentTheme.getCssFile();
        String resolvedCssUrl = tryResolveCss(cssFile);
        if (resolvedCssUrl != null) {
            root.getStylesheets().add(resolvedCssUrl);
            if (scene != null) scene.getStylesheets().clear();
            if (scene != null) scene.getStylesheets().add(resolvedCssUrl);
        }
    }

    /**
     * Tries a fallback classpath location so the app still starts
     * even when IDE and Maven resolve resources differently.
     */
    private String tryResolveCss(String cssFile) {
        var url = getClass().getResource(cssFile);
        if (url == null) {
            // Fallback path with package prefix.
            url = getClass().getResource("/deneme/" + cssFile);
        }
        return url != null ? url.toExternalForm() : null;
    }

    private void registerShortcuts() {
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN), this::doSave);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.P, KeyCombination.CONTROL_DOWN), this::doExportPdf);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.I, KeyCombination.CONTROL_DOWN), this::doImportFullBackup);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.E, KeyCombination.CONTROL_DOWN), this::doExportFullBackup);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F1), this::showAbout);
    }

    private void showScreen(Node content) {
        clearSceneWidthLayoutListener();
        root.getChildren().clear();
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.getStyleClass().add("main-scroll");
        scroll.setStyle("-fx-background-color: rgba(0,0,0,0);");
        StackPane.setAlignment(scroll, Pos.CENTER);
        root.getChildren().add(scroll);
    }

    private void clearSceneWidthLayoutListener() {
        if (scene != null && sceneWidthLayoutListener != null) {
            scene.widthProperty().removeListener(sceneWidthLayoutListener);
            sceneWidthLayoutListener = null;
        }
    }

    private void bindSceneWidthLayout(Runnable relayout) {
        clearSceneWidthLayoutListener();
        if (scene == null) return;
        sceneWidthLayoutListener = (observable, oldWidth, newWidth) -> relayout.run();
        scene.widthProperty().addListener(sceneWidthLayoutListener);
        Platform.runLater(relayout);
    }

    private Button iconStackButton(String styleClass, String glyph, String line1, String line2) {
        Label glyphLabel = new Label(glyph);
        glyphLabel.getStyleClass().add("btn-glyph");
        glyphLabel.setMouseTransparent(true);
        Label titleLabel = new Label(line1 != null ? line1 : "");
        titleLabel.getStyleClass().add("btn-glyph-title");
        titleLabel.setTextAlignment(TextAlignment.CENTER);
        titleLabel.setMouseTransparent(true);
        Label subtitleLabel = new Label(line2 != null ? line2 : "");
        subtitleLabel.getStyleClass().add("btn-glyph-subtitle");
        subtitleLabel.setTextAlignment(TextAlignment.CENTER);
        subtitleLabel.setMouseTransparent(true);
        VBox graphic = new VBox(2, glyphLabel, titleLabel, subtitleLabel);
        graphic.setAlignment(Pos.CENTER);
        Button actionButton = new Button();
        actionButton.setGraphic(graphic);
        actionButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        actionButton.getStyleClass().addAll(styleClass, "btn-action");
        actionButton.setMinWidth(190);
        actionButton.setPrefWidth(190);
        actionButton.setMaxWidth(190);
        actionButton.setMinHeight(96);
        actionButton.setPrefHeight(96);
        actionButton.setWrapText(true);
        actionButton.setTextOverrun(OverrunStyle.CLIP);
        return actionButton;
    }

    private VBox labeledFieldColumn(String labelText, TextField field) {
        VBox fieldColumn = new VBox(6);
        Label fieldLabel = new Label(labelText);
        fieldLabel.getStyleClass().add("field-label");
        fieldColumn.getChildren().addAll(fieldLabel, field);
        return fieldColumn;
    }

    /** Ensure all text fields stay high-contrast and readable on every theme. */
    private void applyInputStyle(TextField textField) {
        if (!textField.getStyleClass().contains("app-input")) {
            textField.getStyleClass().add("app-input");
        }
        textField.setOpacity(1.0);
    }

    // ---------- Home screen ----------
    private void showHomeScreen() {
        VBox shell = new VBox(8);
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setMaxWidth(620);
        shell.getStyleClass().add("app-shell");

        Region accentBar = new Region();
        accentBar.getStyleClass().add("accent-bar");
        accentBar.setPrefHeight(4);
        accentBar.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(20);
        card.getStyleClass().add("card");
        card.setMaxWidth(620);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPadding(new Insets(28));

        Label title = new Label(AppInfo.NAME);
        title.getStyleClass().addAll("title", "hero-title");
        Label subtitle = new Label("Calculate your average, save it, and review your history");
        subtitle.getStyleClass().add("subtitle");

        HBox themeBox = new HBox(12);
        themeBox.setAlignment(Pos.CENTER_LEFT);
        Label themeLabel = new Label("Theme");
        themeLabel.getStyleClass().add("field-label");
        ComboBox<AppTheme> themeCombo = new ComboBox<>();
        themeCombo.getStyleClass().add("combo-theme");
        themeCombo.getItems().addAll(AppTheme.values());
        themeCombo.setValue(currentTheme);
        themeCombo.setMaxWidth(220);
        themeCombo.setConverter(new javafx.util.StringConverter<AppTheme>() {
            @Override
            public String toString(AppTheme theme) { return theme != null ? theme.getDisplayName() : ""; }
            @Override
            public AppTheme fromString(String ignoredInput) { return null; }
        });
        themeCombo.setOnAction(e -> {
            currentTheme = themeCombo.getValue();
            applyTheme();
        });
        themeBox.getChildren().addAll(themeLabel, themeCombo);

        Label listHeading = new Label(IC_LIST + "  Saved semesters");
        listHeading.getStyleClass().add("section-heading");

        ObservableList<SemesterRecord> source = FXCollections.observableArrayList(dataService.listSavedSemesters());
        FilteredList<SemesterRecord> filtered = new FilteredList<>(source, r -> true);
        SortedList<SemesterRecord> sorted = new SortedList<>(filtered);

        TextField searchField = new TextField();
        searchField.setPromptText("Search: semester, first name, last name...");
        searchField.setPrefWidth(250);
        applyInputStyle(searchField);

        ComboBox<String> sortCombo = new ComboBox<>();
        sortCombo.getItems().addAll(
                "Date (Newest -> Oldest)",
                "Date (Oldest -> Newest)",
                "Score (High -> Low)",
                "Score (Low -> High)",
                "Semester (A -> Z)"
        );
        sortCombo.setValue("Date (Newest -> Oldest)");
        sortCombo.getStyleClass().add("combo-theme");

        Runnable applySort = () -> sorted.setComparator(currentHomeComparator(sortCombo.getValue()));
        applySort.run();

        searchField.textProperty().addListener((observable, previousValue, searchText) -> {
            String normalizedQuery = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(record -> {
                if (normalizedQuery.isEmpty()) return true;
                String normalizedSemesterName = record.getSemesterName() != null ? record.getSemesterName().toLowerCase(Locale.ROOT) : "";
                String normalizedStudentName = record.getStudent() != null && record.getStudent().getName() != null
                        ? record.getStudent().getName().toLowerCase(Locale.ROOT) : "";
                String normalizedStudentSurname = record.getStudent() != null && record.getStudent().getSurname() != null
                        ? record.getStudent().getSurname().toLowerCase(Locale.ROOT) : "";
                return normalizedSemesterName.contains(normalizedQuery)
                        || normalizedStudentName.contains(normalizedQuery)
                        || normalizedStudentSurname.contains(normalizedQuery);
            });
        });
        sortCombo.valueProperty().addListener((observable, previousValue, selectedValue) -> applySort.run());

        HBox listTools = new HBox(10, searchField, sortCombo);
        listTools.setAlignment(Pos.CENTER_LEFT);

        ListView<SemesterRecord> listView = new ListView<>();
        listView.getStyleClass().add("records-list");
        listView.setPrefHeight(220);
        listView.setMinHeight(160);
        listView.setPlaceholder(new Label("No records yet"));
        listView.setItems(sorted);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(SemesterRecord record, boolean empty) {
                super.updateItem(record, empty);
                if (empty || record == null) setText(null);
                else setText(record.getSemesterName() + " — " + record.getStudent().getName() + " " + record.getStudent().getSurname()
                        + " — " + String.format("%.2f", record.getOutOfHundred()));
            }
        });

        Button openBtn = iconStackButton("btn-primary", IC_OPEN, "Open", "selected record");
        openBtn.setOnAction(e -> {
            SemesterRecord selectedRecord = listView.getSelectionModel().getSelectedItem();
            if (selectedRecord != null) showLoadedResults(selectedRecord);
        });

        Button newBtn = iconStackButton("btn-primary", IC_NEW, "New", "calculation");
        newBtn.setDefaultButton(true);
        newBtn.setOnAction(e -> showLoginScreen());

        Button deleteBtn = iconStackButton("btn-secondary", IC_DELETE, "Delete", "selected record");
        deleteBtn.setOnAction(e -> {
            SemesterRecord selectedRecord = listView.getSelectionModel().getSelectedItem();
            if (selectedRecord != null) {
                dataService.delete(selectedRecord.getId());
                source.remove(selectedRecord);
            }
        });

        FlowPane buttons = new FlowPane();
        buttons.setHgap(14);
        buttons.setVgap(12);
        buttons.setAlignment(Pos.CENTER);
        buttons.getChildren().addAll(openBtn, newBtn, deleteBtn);

        FlowPane backupRow = new FlowPane(12, 12);
        backupRow.setAlignment(Pos.CENTER);
        Button exportBackupBtn = new Button("Export all (JSON)");
        exportBackupBtn.getStyleClass().add("btn-secondary");
        exportBackupBtn.setTooltip(new Tooltip("Backup all saved semesters into a single file"));
        exportBackupBtn.setOnAction(e -> doExportFullBackup());
        Button importBackupBtn = new Button("Import backup");
        importBackupBtn.getStyleClass().add("btn-secondary");
        importBackupBtn.setTooltip(new Tooltip("Import backup and update matching semester+student records"));
        importBackupBtn.setOnAction(e -> doImportFullBackup());
        backupRow.getChildren().addAll(exportBackupBtn, importBackupBtn);

        Label listMeta = new Label();
        listMeta.getStyleClass().add("insight-text");
        Runnable updateListMeta = () -> {
            int visible = filtered.size();
            int total = source.size();
            double averageScore = total == 0 ? 0.0 : source.stream().mapToDouble(SemesterRecord::getOutOfHundred).average().orElse(0.0);
            listMeta.setText("Shown: " + visible + "/" + total + " • Average: " + String.format(Locale.ROOT, "%.2f", averageScore));
        };
        filtered.addListener((javafx.collections.ListChangeListener<? super SemesterRecord>) change -> updateListMeta.run());
        source.addListener((javafx.collections.ListChangeListener<? super SemesterRecord>) change -> updateListMeta.run());
        updateListMeta.run();

        HBox footerRow = new HBox(16);
        footerRow.setAlignment(Pos.CENTER);
        Label footer = new Label(AppInfo.NAME + " · " + AppInfo.VERSION);
        footer.getStyleClass().add("footer");
        Button aboutBtn = new Button("About");
        aboutBtn.getStyleClass().add("btn-secondary");
        aboutBtn.setOnAction(e -> showAbout());
        footerRow.getChildren().addAll(footer, aboutBtn);

        card.getChildren().addAll(title, subtitle, themeBox, listHeading, listTools, listMeta, listView, buttons, backupRow, footerRow);
        shell.getChildren().addAll(accentBar, card);
        showScreen(shell);
    }

    private static Comparator<SemesterRecord> currentHomeComparator(String mode) {
        Comparator<SemesterRecord> byDateDesc = Comparator.comparing(
                SemesterRecord::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())
        );
        Comparator<SemesterRecord> byDateAsc = Comparator.comparing(
                SemesterRecord::getCreatedAt,
                Comparator.nullsLast(Comparator.naturalOrder())
        );
        Comparator<SemesterRecord> byScoreDesc = Comparator.comparingDouble(SemesterRecord::getOutOfHundred).reversed();
        Comparator<SemesterRecord> byScoreAsc = Comparator.comparingDouble(SemesterRecord::getOutOfHundred);
        Comparator<SemesterRecord> bySem = Comparator.comparing(
                record -> record.getSemesterName() != null ? record.getSemesterName().toLowerCase(Locale.ROOT) : "",
                Comparator.naturalOrder()
        );
        if ("Date (Oldest -> Newest)".equals(mode)) return byDateAsc;
        if ("Score (High -> Low)".equals(mode)) return byScoreDesc;
        if ("Score (Low -> High)".equals(mode)) return byScoreAsc;
        if ("Semester (A -> Z)".equals(mode)) return bySem;
        return byDateDesc;
    }

    private void showLoadedResults(SemesterRecord record) {
        student = record.getStudent();
        lessonsList.clear();
        lessonsList.addAll(record.getLessons());
        currentSemesterName = record.getSemesterName();
        showResultsScreen(record.getGpa(), record.getOutOfHundred(), true);
    }

    // ---------- Login screen ----------
    private void showLoginScreen() {
        currentSemesterName = "";
        student = null;
        lessonsList.clear();

        VBox shell = new VBox(8);
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setMaxWidth(900);
        shell.getStyleClass().add("app-shell");
        Region accentBar = new Region();
        accentBar.getStyleClass().add("accent-bar");
        accentBar.setPrefHeight(4);
        accentBar.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(20);
        card.getStyleClass().add("card");
        card.setMaxWidth(900);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPadding(new Insets(32));

        Label title = new Label("Student information");
        title.getStyleClass().addAll("title", "hero-title");
        Label subtitle = new Label("Enter your details and course count to start");
        subtitle.getStyleClass().add("subtitle");
        Label dateLabel = new Label("Date: " + LocalDateTime.now().format(dateFormatter));
        dateLabel.getStyleClass().add("datetime");

        nameField = new TextField();
        nameField.setPromptText("First name");
        surnameField = new TextField();
        surnameField.setPromptText("Last name");
        numberOfLessonsField = new TextField();
        numberOfLessonsField.setPromptText("Between 2 and 30");
        applyInputStyle(nameField);
        applyInputStyle(surnameField);
        applyInputStyle(numberOfLessonsField);

        StackPane formHost = new StackPane();
        formHost.getStyleClass().add("form-host");

        Runnable relayoutLogin = () -> {
            boolean wide = scene != null && scene.getWidth() >= WIDE_LAYOUT_MIN_WIDTH;
            formHost.getChildren().clear();
            if (wide) {
                GridPane formGrid = new GridPane();
                formGrid.setHgap(24);
                formGrid.setVgap(16);
                ColumnConstraints leftColumn = new ColumnConstraints();
                leftColumn.setPercentWidth(50);
                ColumnConstraints rightColumn = new ColumnConstraints();
                rightColumn.setPercentWidth(50);
                formGrid.getColumnConstraints().addAll(leftColumn, rightColumn);
                formGrid.add(labeledFieldColumn("First name", nameField), 0, 0);
                formGrid.add(labeledFieldColumn("Last name", surnameField), 1, 0);
                VBox lessonsCol = labeledFieldColumn("Course count", numberOfLessonsField);
                formGrid.add(lessonsCol, 0, 1);
                GridPane.setColumnSpan(lessonsCol, 2);
                formHost.getChildren().add(formGrid);
            } else {
                VBox stack = new VBox(16,
                        labeledFieldColumn("First name", nameField),
                        labeledFieldColumn("Last name", surnameField),
                        labeledFieldColumn("Course count", numberOfLessonsField));
                formHost.getChildren().add(stack);
            }
        };

        Label genderLabel = new Label("Gender");
        genderLabel.getStyleClass().add("field-label");
        genderGroup = new ToggleGroup();
        RadioButton male = new RadioButton("Male");
        RadioButton female = new RadioButton("Female");
        male.setToggleGroup(genderGroup);
        female.setToggleGroup(genderGroup);
        male.getStyleClass().add("radio-button");
        female.getStyleClass().add("radio-button");
        HBox genderBox = new HBox(24);
        genderBox.getChildren().addAll(male, female);

        Button nextBtn = new Button(IC_NEXT + "  Next");
        nextBtn.getStyleClass().add("btn-primary");
        nextBtn.setDefaultButton(true);
        nextBtn.setOnAction(e -> onLoginNext());

        Button backBtn = new Button(IC_BACK + "  Home");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setOnAction(e -> showHomeScreen());

        card.getChildren().addAll(title, subtitle, dateLabel, formHost, genderLabel, genderBox, nextBtn, backBtn);
        shell.getChildren().addAll(accentBar, card);
        showScreen(shell);
        bindSceneWidthLayout(relayoutLogin);
    }

    private void onLoginNext() {
        String name = nameField.getText().trim();
        String surname = surnameField.getText().trim();
        String numStr = numberOfLessonsField.getText().trim();

        if (name.isEmpty() || surname.isEmpty()) {
            showError("Please fill in first and last name.");
            return;
        }
        if (numStr.isEmpty()) {
            showError("Please enter the course count.");
            return;
        }
        if (genderGroup.getSelectedToggle() == null) {
            showError("Please select a gender.");
            return;
        }

        int numLessons;
        try {
            numLessons = Integer.parseInt(numStr);
        } catch (NumberFormatException ex) {
            showError("Course count must be a valid number.");
            return;
        }
        if (numLessons < MIN_LESSONS || numLessons > MAX_LESSONS) {
            showError("Course count must be between " + MIN_LESSONS + " and " + MAX_LESSONS + ".");
            return;
        }

        String gender = ((RadioButton) genderGroup.getSelectedToggle()).getText();
        student = new Student(name, surname, gender);
        buildLessonsScreen(numLessons);
    }

    // ---------- Courses screen ----------
    private void buildLessonsScreen(int numLessons) {
        lessonNameFields.clear();
        creditFields.clear();
        examCountFields.clear();

        VBox shell = new VBox(8);
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setMaxWidth(Double.MAX_VALUE);
        shell.getStyleClass().add("app-shell");
        Region accentBar = new Region();
        accentBar.getStyleClass().add("accent-bar");
        accentBar.setPrefHeight(4);
        accentBar.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(24));
        card.setMaxWidth(Double.MAX_VALUE);

        Label title = new Label("Course information");
        title.getStyleClass().addAll("title", "hero-title");
        Label hint = new Label("Enter name, credit, and exam count for each course");
        hint.getStyleClass().add("subtitle");

        ScrollPane scroll = new ScrollPane();
        scroll.getStyleClass().add("inner-scroll");
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");

        VBox lessonCards = new VBox(12);
        lessonCards.getStyleClass().add("lessons-card-list");

        for (int lessonIndex = 0; lessonIndex < numLessons; lessonIndex++) {
            int courseNumber = lessonIndex + 1;
            TextField courseNameField = new TextField();
            courseNameField.setPromptText("Up to " + MAX_LESSON_NAME_LENGTH + " characters");
            applyInputStyle(courseNameField);

            // Keep course name field wider than numeric inputs.
            courseNameField.setPrefWidth(200);
            TextField creditField = new TextField();
            creditField.setPromptText("1-10");
            creditField.setAlignment(Pos.CENTER);
            creditField.setPrefWidth(95);
            applyInputStyle(creditField);
            creditField.setTextFormatter(new TextFormatter<>(change -> {
                String candidateValue = change.getControlNewText();
                if (!candidateValue.matches("\\d{0,2}")) return null;
                if (candidateValue.isEmpty()) return change;
                try {
                    int parsedValue = Integer.parseInt(candidateValue);
                    return (parsedValue <= MAX_CREDIT) ? change : null;
                } catch (Exception ignored) {
                    return null;
                }
            }));
            TextField examCountField = new TextField();
            examCountField.setPromptText("2 or 3");
            examCountField.setAlignment(Pos.CENTER);
            examCountField.setPrefWidth(120);
            applyInputStyle(examCountField);
            examCountField.setTextFormatter(new TextFormatter<>(change -> {
                String candidateValue = change.getControlNewText();
                if (!candidateValue.matches("\\d{0,1}")) return null;
                if (candidateValue.isEmpty()) return change;
                try {
                    int parsedValue = Integer.parseInt(candidateValue);
                    return (parsedValue <= MAX_EXAMS) ? change : null;
                } catch (Exception ignored) {
                    return null;
                }
            }));

            lessonNameFields.add(courseNameField);
            creditFields.add(creditField);
            examCountFields.add(examCountField);

            Label courseLabel = new Label("Course " + courseNumber);
            courseLabel.getStyleClass().add("field-label");

            VBox courseNameColumn = labeledFieldColumn("Course Name", courseNameField);
            VBox creditColumn = labeledFieldColumn("Credit", creditField);
            VBox examCountColumn = labeledFieldColumn("Exam Count", examCountField);

            courseNameField.setMinWidth(220);
            courseNameField.setMaxWidth(Double.MAX_VALUE);
            creditField.setMinWidth(120);
            examCountField.setMinWidth(140);

            FlowPane rowFields = new FlowPane();
            rowFields.setHgap(12);
            rowFields.setVgap(10);
            rowFields.setAlignment(Pos.CENTER_LEFT);
            rowFields.getChildren().addAll(courseNameColumn, creditColumn, examCountColumn);

            VBox lessonCard = new VBox(8, courseLabel, rowFields);
            lessonCard.getStyleClass().add("input-row-card");
            lessonCards.getChildren().add(lessonCard);
        }
        scroll.setContent(lessonCards);

        Button nextBtn = new Button(IC_NEXT + "  Next");
        nextBtn.getStyleClass().add("btn-primary");
        nextBtn.setDefaultButton(true);
        nextBtn.setPrefHeight(44);
        nextBtn.setOnAction(e -> onLessonsNext());
        Button backBtn = new Button(IC_BACK + "  Back");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setPrefHeight(44);
        backBtn.setOnAction(e -> showLoginScreen());

        HBox actions = new HBox(16, nextBtn, backBtn);
        actions.setAlignment(Pos.CENTER);
        nextBtn.setPrefWidth(160);
        backBtn.setPrefWidth(140);
        card.getChildren().addAll(title, hint, scroll, actions);
        shell.getChildren().addAll(accentBar, card);
        showScreen(shell);
        Runnable relayoutLessons = () -> {
            if (scene == null) return;
            double cardWidth = Math.max(560, Math.min(1220, scene.getWidth() - 70));
            card.setMaxWidth(cardWidth);
            scroll.setPrefViewportHeight(Math.max(260, scene.getHeight() - 300));
        };
        bindSceneWidthLayout(relayoutLessons);
    }

    private void onLessonsNext() {
        Set<String> uniqueLessonNames = new HashSet<>();
        for (int lessonIndex = 0; lessonIndex < lessonNameFields.size(); lessonIndex++) {
            String lessonName = lessonNameFields.get(lessonIndex).getText().trim();
            if (lessonName.isEmpty()) {
                showError("All course names must be filled.");
                return;
            }
            if (lessonName.length() > MAX_LESSON_NAME_LENGTH) {
                showError("Course name can be at most " + MAX_LESSON_NAME_LENGTH + " characters.");
                return;
            }
            if (!uniqueLessonNames.add(lessonName)) {
                showError("Duplicate course name is not allowed: " + lessonName);
                return;
            }
            String creditText = creditFields.get(lessonIndex).getText().trim();
            if (creditText.isEmpty()) {
                showError("Credit fields must be filled.");
                return;
            }
            int creditValue;
            try {
                creditValue = Integer.parseInt(creditText);
            } catch (NumberFormatException ex) {
                showError("Enter a number in credit fields (1-10).");
                return;
            }
            if (creditValue < MIN_CREDIT || creditValue > MAX_CREDIT) {
                showError("Credit must be between " + MIN_CREDIT + " and " + MAX_CREDIT + ".");
                return;
            }
            String examCountText = examCountFields.get(lessonIndex).getText().trim();
            if (examCountText.isEmpty()) {
                showError("Exam count fields must be filled.");
                return;
            }
            int examCountValue;
            try {
                examCountValue = Integer.parseInt(examCountText);
            } catch (NumberFormatException ex) {
                showError("Exam count must be 2 or 3.");
                return;
            }
            if (examCountValue < MIN_EXAMS || examCountValue > MAX_EXAMS) {
                showError("Exam count must be 2 or 3.");
                return;
            }
        }
        buildExamScoresScreen();
    }

    // ---------- Exam scores screen ----------
    private void buildExamScoresScreen() {
        lessonExamFields.clear();
        lessonWeightFields.clear();

        VBox shell = new VBox(8);
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setMaxWidth(Double.MAX_VALUE);
        shell.getStyleClass().add("app-shell");
        Region accentBar = new Region();
        accentBar.getStyleClass().add("accent-bar");
        accentBar.setPrefHeight(4);
        accentBar.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(24));
        card.setMaxWidth(Double.MAX_VALUE);

        Label title = new Label("Exam scores");
        title.getStyleClass().addAll("title", "hero-title");
        Label hint = new Label("Enter course-specific exam weights (total 100%) and scores for each course.");
        hint.getStyleClass().add("subtitle");
        hint.setWrapText(true);

        ScrollPane scroll = new ScrollPane();
        scroll.getStyleClass().add("inner-scroll");
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");

        VBox examCards = new VBox(12);
        examCards.getStyleClass().add("lessons-card-list");

        for (int i = 0; i < lessonNameFields.size(); i++) {
            String lessonName = lessonNameFields.get(i).getText().trim();
            int numExams = Integer.parseInt(examCountFields.get(i).getText().trim());
            Label lessonLabel = new Label(lessonName);
            lessonLabel.getStyleClass().add("field-label");
            lessonLabel.setMaxWidth(Double.MAX_VALUE);
            lessonLabel.setWrapText(true);

            List<TextField> examFields = new ArrayList<>();
            List<TextField> weightFields = new ArrayList<>();

            VBox lessonCard = new VBox(10);
            lessonCard.getStyleClass().add("input-row-card");
            lessonCard.getChildren().add(lessonLabel);

            for (int j = 0; j < numExams; j++) {
                Label examTitle = new Label("Exam " + (j + 1));
                examTitle.getStyleClass().add("weight-slot-label");

                TextField examWeightField = createExamWeightField(defaultWeightPercent(numExams, j));
                TextField examScoreField = createExamScoreField();
                weightFields.add(examWeightField);
                examFields.add(examScoreField);

                VBox weightCol = labeledFieldColumn("Weight %", examWeightField);
                VBox scoreCol = labeledFieldColumn("Score", examScoreField);
                weightCol.getStyleClass().add("exam-score-cell");
                scoreCol.getStyleClass().add("exam-score-cell");

                HBox examRow = new HBox(12, weightCol, scoreCol);
                examRow.setAlignment(Pos.CENTER_LEFT);
                lessonCard.getChildren().addAll(examTitle, examRow);
            }

            lessonExamFields.put(lessonName, examFields);
            lessonWeightFields.put(lessonName, weightFields);
            examCards.getChildren().add(lessonCard);
        }
        scroll.setContent(examCards);

        Button nextBtn = new Button(IC_CHART + "  Calculate");
        nextBtn.getStyleClass().add("btn-primary");
        nextBtn.setDefaultButton(true);
        nextBtn.setPrefHeight(44);
        nextBtn.setOnAction(e -> onCalculate());
        Button backBtn = new Button(IC_BACK + "  Back");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setPrefHeight(44);
        backBtn.setOnAction(e -> buildLessonsScreen(lessonNameFields.size()));

        HBox actions = new HBox(16, nextBtn, backBtn);
        actions.setAlignment(Pos.CENTER);
        nextBtn.setPrefWidth(170);
        backBtn.setPrefWidth(140);
        card.getChildren().addAll(title, hint, scroll, actions);
        shell.getChildren().addAll(accentBar, card);
        showScreen(shell);
        Runnable relayoutExam = () -> {
            if (scene == null) return;
            double cardWidth = Math.max(620, Math.min(1380, scene.getWidth() - 70));
            card.setMaxWidth(cardWidth);
            scroll.setPrefViewportHeight(Math.max(280, scene.getHeight() - 300));
        };
        bindSceneWidthLayout(relayoutExam);
    }

    private static String defaultWeightPercent(int numExams, int examIndex) {
        if (numExams == 2) {
            return examIndex == 0 ? "50" : "50";
        }
        return examIndex == 0 ? "30" : (examIndex == 1 ? "30" : "40");
    }

    private TextField createExamWeightField(String defaultPercent) {
        TextField weightField = new TextField(defaultPercent);
        weightField.setPromptText("%");
        weightField.setPrefWidth(72);
        weightField.setMaxWidth(88);
        weightField.setAlignment(Pos.CENTER_RIGHT);
        applyInputStyle(weightField);
        weightField.getStyleClass().add("weight-field");
        weightField.setTextFormatter(new TextFormatter<>(change -> {
            String candidateValue = change.getControlNewText();
            if (candidateValue.isEmpty()) return change;
            String normalizedValue = candidateValue.replace(',', '.');
            if (!normalizedValue.matches("[0-9]+(\\.[0-9]{0,2})?")) return null;
            try {
                double parsedValue = Double.parseDouble(normalizedValue);
                return parsedValue <= 100.001 ? change : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }));
        return weightField;
    }

    private TextField createExamScoreField() {
        TextField scoreField = new TextField();
        scoreField.setPromptText("0–100");
        scoreField.setAlignment(Pos.CENTER);
        scoreField.setPrefWidth(72);
        scoreField.setMaxWidth(88);
        applyInputStyle(scoreField);
        scoreField.setTextFormatter(new TextFormatter<>(change -> {
            String candidateValue = change.getControlNewText();
            if (!candidateValue.matches("\\d{0,3}")) return null;
            if (candidateValue.isEmpty()) return change;
            try {
                int parsedValue = Integer.parseInt(candidateValue);
                return (parsedValue <= 100) ? change : null;
            } catch (Exception ignored) {
                return null;
            }
        }));
        return scoreField;
    }

    private static String formatWeightsSummaryFromFields(List<TextField> weightFields) {
        if (weightFields == null || weightFields.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < weightFields.size(); i++) {
            if (i > 0) sb.append(" · ");
            String raw = weightFields.get(i).getText().trim().replace(',', '.');
            sb.append(raw).append('%');
        }
        return sb.toString();
    }

    /**
     * Parses exam weight percentages and verifies total equals 100.
     * @return normalized weights in range 0..1
     */
    private double[] parseExamWeightsOrAbort(List<TextField> fields, String groupLabel) {
        if (fields.isEmpty()) return new double[0];
        double percentageTotal = 0;
        double[] percents = new double[fields.size()];
        for (int i = 0; i < fields.size(); i++) {
            String raw = fields.get(i).getText().trim().replace(',', '.');
            if (raw.isEmpty()) {
                showError(groupLabel + ": Please enter all exam percentages.");
                return null;
            }
            double parsedPercent;
            try {
                parsedPercent = Double.parseDouble(raw);
            } catch (NumberFormatException ex) {
                showError(groupLabel + ": Enter a valid percentage (e.g. 30 or 30.5).");
                return null;
            }
            if (parsedPercent < 0 || parsedPercent > 100) {
                showError(groupLabel + ": Percentages must be between 0 and 100.");
                return null;
            }
            percents[i] = parsedPercent;
            percentageTotal += parsedPercent;
        }
        if (Math.abs(percentageTotal - 100.0) > 0.05) {
            showError(groupLabel + ": Exam percentages must total 100 (current: "
                    + String.format(Locale.US, "%.2f", percentageTotal) + ").");
            return null;
        }
        double[] w = new double[percents.length];
        for (int i = 0; i < percents.length; i++) {
            w[i] = percents[i] / 100.0;
        }
        return w;
    }

    private void onCalculate() {
        lessonsList.clear();
        for (int i = 0; i < lessonNameFields.size(); i++) {
            String lessonName = lessonNameFields.get(i).getText().trim();
            List<TextField> examScoreFields = lessonExamFields.get(lessonName);
            List<TextField> weightFields = lessonWeightFields.get(lessonName);
            if (examScoreFields == null || weightFields == null) {
                continue;
            }

            int credit = Integer.parseInt(creditFields.get(i).getText().trim());
            int numExams = Integer.parseInt(examCountFields.get(i).getText().trim());
            if (examScoreFields.size() != numExams || weightFields.size() != numExams) {
                showError("Missing exam or weight field for course \"" + lessonName + "\".");
                return;
            }

            double[] weights = parseExamWeightsOrAbort(weightFields, "Course \"" + lessonName + "\"");
            if (weights == null) return;
            if (weights.length != numExams) {
                showError("Course \"" + lessonName + "\": weight count does not match exam count.");
                return;
            }

            double total = 0;
            for (int j = 0; j < examScoreFields.size(); j++) {
                String scoreText = examScoreFields.get(j).getText().trim();
                if (scoreText.isEmpty()) {
                    showError("All exam scores must be entered.");
                    return;
                }
                double score;
                try {
                    score = Double.parseDouble(scoreText);
                } catch (NumberFormatException ex) {
                    showError("Enter a valid number (0-100).");
                    return;
                }
                if (score < 0 || score > 100) {
                    showError("Score must be between 0 and 100.");
                    return;
                }
                total += score * weights[j];
            }
            Lessons lesson = new Lessons(lessonName, credit, total, numExams);
            lesson.setExamWeightsSummary(formatWeightsSummaryFromFields(weightFields));
            lessonsList.add(lesson);
        }

        double[] totals = Calculator.calculateTotals(lessonsList);
        double gradePointAverage = totals[0];
        double outOfHundred = totals[1];
        if (currentSemesterName.isEmpty()) {
            currentSemesterName = LocalDateTime.now().getYear() + " " + (LocalDateTime.now().getMonthValue() <= 6 ? "Spring" : "Fall");
        }
        showResultsScreen(gradePointAverage, outOfHundred, false);
    }

    // ---------- Results screen (save, PDF, print, chart, insights) ----------
    private double resultsGpa;
    private double resultsOutOfHundred;
    private boolean resultsReadOnly;

    private void showResultsScreen(double gradePointAverage, double outOfHundred, boolean readOnly) {
        resultsGpa = gradePointAverage;
        resultsOutOfHundred = outOfHundred;
        resultsReadOnly = readOnly;

        VBox shell = new VBox(8);
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setMaxWidth(1000);
        shell.getStyleClass().add("app-shell");
        Region accentBar = new Region();
        accentBar.getStyleClass().add("accent-bar");
        accentBar.setPrefHeight(4);
        accentBar.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(24));
        card.setMaxWidth(1000);

        Label title = new Label("Results");
        title.getStyleClass().addAll("title", "hero-title");

        String info = student.getName() + " " + student.getSurname() + " • " + student.getGender();
        Label infoLabel = new Label(info);
        infoLabel.getStyleClass().add("student-chip");
        infoLabel.setWrapText(true);

        HBox statsRow = new HBox(16);
        statsRow.setAlignment(Pos.CENTER);
        statsRow.getChildren().addAll(
                buildStatTile("GPA", String.format("%.2f", gradePointAverage)),
                buildStatTile("Out of 100", String.format("%.2f", outOfHundred))
        );
        HBox.setHgrow(statsRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(statsRow.getChildren().get(1), Priority.ALWAYS);

        card.getChildren().addAll(title, infoLabel, statsRow);

        if (!readOnly) {
            TextField semesterNameField = new TextField(currentSemesterName != null ? currentSemesterName : "");
            semesterNameField.setPromptText("Semester name (e.g., 2024 Fall)");
            semesterNameField.setMaxWidth(280);
            applyInputStyle(semesterNameField);
            semesterNameField.getStyleClass().add("semester-field");
            semesterNameField.textProperty().addListener((observable, previousValue, currentValue) -> currentSemesterName = currentValue.trim());
            HBox semesterBox = new HBox(12);
            semesterBox.setAlignment(Pos.CENTER_LEFT);
            Label semesterLabel = new Label("Semester");
            semesterLabel.getStyleClass().add("field-label");
            semesterBox.getChildren().addAll(semesterLabel, semesterNameField);
            card.getChildren().add(semesterBox);
        }

        // Compare current average to the latest previous record.
        List<SemesterRecord> allRecords = dataService.listSavedSemesters();
        Double previousAverage = allRecords.isEmpty() ? null : StatisticsHelper.previousAverage(allRecords, "");
        String changeText = StatisticsHelper.changeText(outOfHundred, previousAverage);
        Label changeLabel = new Label(changeText);
        changeLabel.getStyleClass().add("insight-text");
        changeLabel.setWrapText(true);
        card.getChildren().add(changeLabel);

        // Show top 3 courses by score.
        List<Lessons> top3 = StatisticsHelper.topLessons(lessonsList, 3);
        if (!top3.isEmpty()) {
            StringBuilder topCoursesText = new StringBuilder("Top courses: ");
            for (int lessonIndex = 0; lessonIndex < top3.size(); lessonIndex++) {
                if (lessonIndex > 0) topCoursesText.append(", ");
                topCoursesText.append(top3.get(lessonIndex).getName()).append(" (")
                        .append(String.format("%.1f", top3.get(lessonIndex).getGrade())).append(")");
            }
            Label topLabel = new Label(topCoursesText.toString());
            topLabel.getStyleClass().add("insight-text");
            topLabel.setWrapText(true);
            card.getChildren().add(topLabel);
        }

        Label tableHeading = new Label(IC_LIST + "  Course summary");
        tableHeading.getStyleClass().add("section-heading");

        TableView<ResultRow> table = new TableView<>();
        table.setPlaceholder(new Label("No courses"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<ResultRow, String> courseNameColumn = new TableColumn<>("Course");
        courseNameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        TableColumn<ResultRow, String> weightsColumn = new TableColumn<>("Weights");
        weightsColumn.setCellValueFactory(cellData -> cellData.getValue().weightsProperty());
        weightsColumn.setPrefWidth(160);
        TableColumn<ResultRow, String> creditColumn = new TableColumn<>("Credit");
        creditColumn.setCellValueFactory(cellData -> cellData.getValue().creditProperty());
        TableColumn<ResultRow, String> scoreColumn = new TableColumn<>("Score");
        scoreColumn.setCellValueFactory(cellData -> cellData.getValue().gradeProperty());
        TableColumn<ResultRow, String> letterColumn = new TableColumn<>("Letter");
        letterColumn.setCellValueFactory(cellData -> cellData.getValue().letterProperty());
        table.getColumns().addAll(courseNameColumn, weightsColumn, creditColumn, scoreColumn, letterColumn);
        for (Lessons lesson : lessonsList) {
            String letter = Calculator.calculateGrade(lesson.getGrade());
            String weightSummary = lesson.getExamWeightsSummary();
            if (weightSummary == null || weightSummary.isBlank()) {
                weightSummary = "—";
            }
            table.getItems().add(new ResultRow(lesson.getName(), weightSummary, String.valueOf((int) lesson.getCredits()),
                    String.format("%.2f", lesson.getGrade()), letter));
        }
        table.setPrefHeight(200);
        table.getStyleClass().add("results-table");
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        courseNameColumn.setPrefWidth(170);
        weightsColumn.setPrefWidth(190);
        creditColumn.setPrefWidth(90);
        scoreColumn.setPrefWidth(95);
        letterColumn.setPrefWidth(90);

        VBox lessonCards = new VBox(10);
        lessonCards.getStyleClass().add("lessons-card-list");
        for (Lessons lesson : lessonsList) {
            String letter = Calculator.calculateGrade(lesson.getGrade());
            String weightSummary = lesson.getExamWeightsSummary();
            if (weightSummary == null || weightSummary.isBlank()) weightSummary = "-";

            Label lessonTitle = new Label(lesson.getName());
            lessonTitle.getStyleClass().add("field-label");
            Label detailsLine = new Label(
                    "Weights: " + weightSummary
                    + "  •  Credit: " + (int) lesson.getCredits()
            );
            detailsLine.getStyleClass().addAll("insight-text", "result-card-line");
            detailsLine.setWrapText(true);
            Label scoreLine = new Label(
                    "Score: " + String.format("%.2f", lesson.getGrade())
            );
            scoreLine.getStyleClass().addAll("insight-text", "result-card-line");
            scoreLine.setWrapText(true);
            Label gradeBadge = new Label(letter);
            gradeBadge.getStyleClass().addAll("grade-badge", gradeBadgeClass(letter));
            HBox scoreRow = new HBox(8, scoreLine, gradeBadge);
            scoreRow.setAlignment(Pos.CENTER_LEFT);

            VBox lessonCard = new VBox(6, lessonTitle, detailsLine, scoreRow);
            lessonCard.getStyleClass().add("input-row-card");
            lessonCards.getChildren().add(lessonCard);
        }

        Label chartHeading = new Label(IC_CHART + "  Score distribution");
        chartHeading.getStyleClass().add("section-heading");

        // Chart: per-course scores.
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis(0, 100, 10);
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(null);
        chart.setLegendVisible(false);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Lessons lesson : lessonsList) {
            series.getData().add(new XYChart.Data<>(lesson.getName(), lesson.getGrade()));
        }
        chart.getData().add(series);
        chart.setPrefHeight(240);
        chart.setCategoryGap(12);
        chart.setBarGap(4);
        chart.getStyleClass().add("chart");

        VBox tableChartHost = new VBox();
        tableChartHost.getStyleClass().add("table-chart-host");

        Runnable relayoutResults = () -> {
            tableChartHost.getChildren().clear();
            boolean wide = scene != null && scene.getWidth() >= WIDE_LAYOUT_MIN_WIDTH;
            if (wide) {
                HBox splitLayoutRow = new HBox(20);
                VBox tablePanel = new VBox(12, tableHeading, table);
                VBox chartPanel = new VBox(12, chartHeading, chart);
                HBox.setHgrow(tablePanel, Priority.ALWAYS);
                HBox.setHgrow(chartPanel, Priority.ALWAYS);
                splitLayoutRow.getChildren().addAll(tablePanel, chartPanel);
                tableChartHost.getChildren().add(splitLayoutRow);
            } else {
                tableChartHost.getChildren().addAll(tableHeading, lessonCards, chartHeading, chart);
            }
        };

        FlowPane actionButtons = new FlowPane();
        actionButtons.setHgap(12);
        actionButtons.setVgap(12);
        actionButtons.setAlignment(Pos.CENTER);
        if (!readOnly) {
            Button saveBtn = new Button(IC_SAVE + "  Save");
            saveBtn.getStyleClass().add("btn-primary");
            saveBtn.setWrapText(true);
            saveBtn.setTextOverrun(OverrunStyle.CLIP);
            saveBtn.setOnAction(e -> doSave());
            Button pdfBtn = new Button(IC_PDF + "  PDF");
            pdfBtn.getStyleClass().add("btn-secondary");
            pdfBtn.setWrapText(true);
            pdfBtn.setTextOverrun(OverrunStyle.CLIP);
            pdfBtn.setOnAction(e -> doExportPdf());
            Button printBtn = new Button(IC_PRINT + "  Print");
            printBtn.getStyleClass().add("btn-secondary");
            printBtn.setWrapText(true);
            printBtn.setTextOverrun(OverrunStyle.CLIP);
            printBtn.setOnAction(e -> doPrint(shell));
            actionButtons.getChildren().addAll(saveBtn, pdfBtn, printBtn);
        }

        Button backBtn = new Button((readOnly ? IC_BACK + "  Home" : IC_BACK + "  Start over"));
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setWrapText(true);
        backBtn.setTextOverrun(OverrunStyle.CLIP);
        backBtn.setOnAction(e -> showHomeScreen());

        actionButtons.getChildren().add(backBtn);

        Label footer = new Label(AppInfo.NAME);
        footer.getStyleClass().add("footer");

        card.getChildren().addAll(tableChartHost, actionButtons, footer);
        shell.getChildren().addAll(accentBar, card);
        showScreen(shell);
        bindSceneWidthLayout(relayoutResults);
    }

    private static String gradeBadgeClass(String letter) {
        if (letter == null) return "badge-f";
        return switch (letter) {
            case "A1", "A2", "A3" -> "badge-a";
            case "B1", "B2", "B3" -> "badge-b";
            case "C1", "C2", "C3" -> "badge-c";
            case "D" -> "badge-d";
            default -> "badge-f";
        };
    }

    private VBox buildStatTile(String caption, String value) {
        VBox statTile = new VBox(6);
        statTile.setAlignment(Pos.CENTER_LEFT);
        statTile.getStyleClass().add("stat-tile");
        statTile.setMaxWidth(Double.MAX_VALUE);
        Label captionLabel = new Label(caption.toUpperCase(Locale.ROOT));
        captionLabel.getStyleClass().add("stat-tile-caption");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-tile-value");
        statTile.getChildren().addAll(captionLabel, valueLabel);
        return statTile;
    }

    private void doSave() {
        if (student == null || lessonsList.isEmpty()) return;
        String semesterName = currentSemesterName != null && !currentSemesterName.isEmpty()
                ? currentSemesterName
                : (LocalDateTime.now().getYear() + " " + (LocalDateTime.now().getMonthValue() <= 6 ? "Spring" : "Fall"));
        SemesterRecord record = new SemesterRecord(semesterName, student, lessonsList, resultsGpa, resultsOutOfHundred);
        try {
            dataService.save(record);
            showInfo("Record saved successfully.");
        } catch (IOException ex) {
            showError("Could not save record: " + ex.getMessage());
        }
    }

    private void doExportPdf() {
        if (student == null || lessonsList.isEmpty()) return;
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save PDF");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        java.io.File selectedFile = fileChooser.showSaveDialog(stage);
        if (selectedFile == null) return;
        try {
            Class<?> pdfExportServiceClass = Class.forName("deneme.service.PdfExportService");
            Object pdfExportService = pdfExportServiceClass.getDeclaredConstructor().newInstance();
            var exportMethod = pdfExportServiceClass.getMethod(
                    "export",
                    Student.class,
                    List.class,
                    double.class,
                    double.class,
                    String.class,
                    java.nio.file.Path.class
            );
            exportMethod.invoke(pdfExportService,
                    student,
                    lessonsList,
                    resultsGpa,
                    resultsOutOfHundred,
                    currentSemesterName != null ? currentSemesterName : "Semester",
                    selectedFile.toPath());
            showInfo("PDF saved: " + selectedFile.getAbsolutePath());
        } catch (ClassNotFoundException ex) {
            showError("OpenPDF library was not found for PDF export.");
        } catch (ReflectiveOperationException | RuntimeException ex) {
            showError("Could not create PDF: " + ex.getMessage());
        } catch (Exception ex) {
            // Reflection wrappers (for example InvocationTargetException) end up here.
            showError("Could not create PDF: " + ex.getMessage());
        }
    }

    private void doPrint(Node node) {
        PrinterJob printerJob = PrinterJob.createPrinterJob();
        if (printerJob != null && printerJob.showPrintDialog(stage)) {
            boolean printSucceeded = printerJob.printPage(node);
            if (printSucceeded) printerJob.endJob();
        }
    }

    private void doExportFullBackup() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save backup file");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        fileChooser.setInitialFileName("grade-calculator-backup.json");
        java.io.File selectedFile = fileChooser.showSaveDialog(stage);
        if (selectedFile == null) return;
        try {
            dataService.writeFullBackup(selectedFile.toPath());
            showInfo("Backup saved:\n" + selectedFile.getAbsolutePath());
        } catch (IOException ex) {
            showError("Could not write backup: " + ex.getMessage());
        }
    }

    private void doImportFullBackup() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Import backup");
        confirm.setHeaderText(null);
        confirm.setContentText("If the same semester and student (first/last name) or same record file exists, records are updated; "
                + "otherwise a new record is added. Continue?");
        Optional<ButtonType> confirmationResult = confirm.showAndWait();
        if (confirmationResult.isEmpty() || confirmationResult.get() != ButtonType.OK) return;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select backup file");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        java.io.File selectedFile = fileChooser.showOpenDialog(stage);
        if (selectedFile == null) return;
        try {
            DataService.ImportStats importStats = dataService.importFullBackup(selectedFile.toPath());
            showInfo(importStats.summaryMessage());
            showHomeScreen();
        } catch (IOException ex) {
            showError("Import failed: " + ex.getMessage());
        }
    }

    private void showAbout() {
        Alert aboutDialog = new Alert(Alert.AlertType.INFORMATION);
        aboutDialog.setTitle("About");
        aboutDialog.setHeaderText(AppInfo.NAME);
        aboutDialog.setContentText("Version: " + AppInfo.VERSION + "\n\n"
                + "Desktop app for grade averages and semester records.\n\n"
                + "Runtime: Java " + System.getProperty("java.version"));
        aboutDialog.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Info");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static class ResultRow {
        private final SimpleStringProperty name = new SimpleStringProperty();
        private final SimpleStringProperty weights = new SimpleStringProperty();
        private final SimpleStringProperty credit = new SimpleStringProperty();
        private final SimpleStringProperty grade = new SimpleStringProperty();
        private final SimpleStringProperty letter = new SimpleStringProperty();

        public ResultRow(String name, String weights, String credit, String grade, String letter) {
            this.name.set(name);
            this.weights.set(weights);
            this.credit.set(credit);
            this.grade.set(grade);
            this.letter.set(letter);
        }

        public SimpleStringProperty nameProperty() { return name; }
        public SimpleStringProperty weightsProperty() { return weights; }
        public SimpleStringProperty creditProperty() { return credit; }
        public SimpleStringProperty gradeProperty() { return grade; }
        public SimpleStringProperty letterProperty() { return letter; }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
