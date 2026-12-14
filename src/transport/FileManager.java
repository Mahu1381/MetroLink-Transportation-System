package transport;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** A single versioned text snapshot commits profiles, passes and history together. */
public final class FileManager {
    private static final String HEADER = "TRANSIT_DATA_V1";
    private final Path file;
    public FileManager(Path directory) { file = directory.toAbsolutePath().resolve("transport.txt"); }
    public Path getFile() { return file; }

    static final class Data {
        final ArrayList<Passenger> passengers = new ArrayList<>();
        final ArrayList<TransportPass> passes = new ArrayList<>();
        final ArrayList<PassTransaction> history = new ArrayList<>();
    }
    Data load() throws IOException {
        Data result = new Data();
        if (!Files.exists(file)) return result;
        HashMap<Integer, Passenger> people = new HashMap<>();
        HashMap<Integer, TransportPass> passes = new HashMap<>();
        HashSet<Integer> transactions = new HashSet<>();
        int lineNumber=1;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            if (!HEADER.equals(reader.readLine())) throw new IOException("Unrecognized data file format: " + file);
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;
                String[] a=line.split("\\|", -1);
                switch (a[0]) {
                    case "P" -> {
                        length(a,7);
                        Passenger p=new Passenger(Integer.parseInt(a[1]), decode(a[2]),decode(a[3]),decode(a[4]),decode(a[5]),decode(a[6]));
                        if (people.putIfAbsent(p.getId(),p)!=null || result.passengers.stream().anyMatch(x->x.getEmail().equals(p.getEmail())))
                            throw new IllegalArgumentException("Duplicate passenger.");
                        result.passengers.add(p);
                    }
                    case "T" -> {
                        length(a,6);
                        int id=Integer.parseInt(a[1]); Passenger p=people.get(Integer.parseInt(a[2]));
                        if(p==null) throw new IllegalArgumentException("Unknown passenger.");
                        LocalDate s=LocalDate.parse(a[4]), e=LocalDate.parse(a[5]);
                        TransportPass pass=switch(PassType.valueOf(a[3])) {
                            case MONTHLY -> new MonthlyPass(id,p,s,e);
                            case STUDENT -> new StudentPass(id,p,s,e);
                        };
                        if(passes.putIfAbsent(id,pass)!=null) throw new IllegalArgumentException("Duplicate pass.");
                        result.passes.add(pass);
                    }
                    case "H" -> {
                        length(a,10);
                        PassTransaction t=new PassTransaction(Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3]),
                            PassTransaction.Action.valueOf(a[4]),PassType.valueOf(a[5]),LocalDate.parse(a[6]),LocalDate.parse(a[7]),LocalDate.parse(a[8]),new BigDecimal(a[9]));
                        TransportPass pass=passes.get(t.getPassId());
                        if(pass==null || pass.getPassenger().getId()!=t.getPassengerId() || pass.getType()!=t.getType() || !transactions.add(t.getId()))
                            throw new IllegalArgumentException("Invalid history reference.");
                        result.history.add(t);
                    }
                    default -> throw new IllegalArgumentException("Unknown record type.");
                }
            }
        } catch (RuntimeException e) { throw new IOException("Invalid saved data at line " + lineNumber + ". Original file retained.", e); }
        return result;
    }
    private static void length(String[] a,int expected) { if(a.length!=expected) throw new IllegalArgumentException("Wrong field count."); }
    private static String encode(String s) { return Base64.getUrlEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    private static String decode(String s) { return new String(Base64.getUrlDecoder().decode(s),StandardCharsets.UTF_8); }

    void save(Collection<Passenger> passengers, Collection<TransportPass> passes, List<PassTransaction> history) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp=Files.createTempFile(file.getParent(),"transport-", ".tmp");
        try {
            try (BufferedWriter writer=Files.newBufferedWriter(temp,StandardCharsets.UTF_8)) {
                writer.write(HEADER); writer.newLine();
                for(Passenger p:passengers) write(writer,"P",p.getId(),encode(p.getName()),encode(p.getEmail()),encode(p.getPhone()),encode(p.getInstitution()),encode(p.getStudentId()));
                for(TransportPass p:passes) write(writer,"T",p.getId(),p.getPassenger().getId(),p.getType().name(),p.getStartDate(),p.getEndDate());
                for(PassTransaction h:history) write(writer,"H",h.getId(),h.getPassId(),h.getPassengerId(),h.getAction(),h.getType().name(),h.getDate(),h.getPeriodStart(),h.getPeriodEnd(),h.getFare());
            }
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException e) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
    private static void write(BufferedWriter w,Object... parts) throws IOException {
        for(int i=0;i<parts.length;i++){if(i>0)w.write('|');w.write(parts[i].toString());} w.newLine();
    }
}
