package transport;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class MonthlyPass extends TransportPass {
    public static final int DAYS = 30;
    public static final BigDecimal FARE = new BigDecimal("50.00");
    public MonthlyPass(int id, Passenger passenger, LocalDate start) {
        this(id, passenger, start, start.plusDays(DAYS - 1L));
    }
    MonthlyPass(int id, Passenger passenger, LocalDate start, LocalDate end) { super(id, passenger, start, end); }
    @Override public PassType getType() { return PassType.MONTHLY; }
    @Override public int getDurationDays() { return DAYS; }
    @Override public BigDecimal getFare() { return FARE; }
    @Override public boolean isEligible(Passenger p) { return p != null; }
    @Override public String getEligibilityDescription() { return "Available to all registered passengers."; }
    @Override protected TransportPass copy(Passenger p, LocalDate start, LocalDate end) { return new MonthlyPass(getId(), p, start, end); }
}
