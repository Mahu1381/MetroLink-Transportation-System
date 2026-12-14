package transport;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class StudentPass extends TransportPass {
    public static final int DAYS = 90;
    public static final BigDecimal FARE = new BigDecimal("75.00");
    public StudentPass(int id, Passenger passenger, LocalDate start) {
        this(id, passenger, start, start.plusDays(DAYS - 1L));
    }
    StudentPass(int id, Passenger passenger, LocalDate start, LocalDate end) { super(id, passenger, start, end); }
    @Override public PassType getType() { return PassType.STUDENT; }
    @Override public int getDurationDays() { return DAYS; }
    @Override public BigDecimal getFare() { return FARE; }
    @Override public boolean isEligible(Passenger p) { return p != null && p.isStudent(); }
    @Override public String getEligibilityDescription() { return "Requires a registered institution and student ID (operator verifies the evidence)."; }
    @Override protected TransportPass copy(Passenger p, LocalDate start, LocalDate end) { return new StudentPass(getId(), p, start, end); }
}
