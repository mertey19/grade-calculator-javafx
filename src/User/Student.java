package User;

public class Student {
    private String name;
    private String surname;
    private String gender;

    public Student(String name, String surname, String gender) {
        this.name = name;
        this.surname = surname;
        this.gender = gender;
    }

    public String getName() {
        return name;
    }

    public String getSurname() {
        return surname;
    }

    /**
     * Backward-compatible alias for older callers.
     */
    @Deprecated
    public String getCinsiyet() {
        return gender;
    }

    public String getGender() {
        return gender;
    }
}
