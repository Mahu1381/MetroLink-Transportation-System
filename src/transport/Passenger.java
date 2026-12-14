package transport;

/** Passenger profile. Changes are made through PassManager so they are persisted. */
public final class Passenger {
    private final int id;
    private final String name, email, phone, institution, studentId;

    public Passenger(int id, String name, String email, String phone,
                     String institution, String studentId) {
        if (id <= 0) throw new IllegalArgumentException("Invalid passenger ID.");
        this.id = id;
        this.name = Validation.required(name, "Full name", 100);
        this.email = Validation.email(email);
        this.phone = Validation.phone(phone);
        this.institution = Validation.optional(institution, "Institution", 120);
        this.studentId = Validation.optional(studentId, "Student ID", 50);
        if (this.institution.isEmpty() != this.studentId.isEmpty())
            throw new IllegalArgumentException("Enter both institution and student ID, or leave both blank.");
    }
    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getInstitution() { return institution; }
    public String getStudentId() { return studentId; }
    public boolean isStudent() { return !studentId.isEmpty(); }
    @Override public String toString() { return "P-" + id + " | " + name; }
}
