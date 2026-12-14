package transport;
public enum PassType {
    MONTHLY("Monthly pass"), STUDENT("Student pass");
    private final String label;
    PassType(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
