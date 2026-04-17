package deneme;

/** Available application themes. */
public enum AppTheme {
    DARK("style.css", "Dark"),
    LIGHT("style-light.css", "Light"),
    BLUE("style-blue.css", "Blue");

    private final String cssFile;
    private final String displayName;

    AppTheme(String cssFile, String displayName) {
        this.cssFile = cssFile;
        this.displayName = displayName;
    }

    public String getCssFile() { return cssFile; }
    public String getDisplayName() { return displayName; }
}
