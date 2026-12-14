package transport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.*;
import java.util.*;

/** Business logic shared by both user interfaces. No GUI dependencies. */
public final class PassManager {
    private final FileManager files;
    private final Clock clock;
    private final LinkedHashMap<Integer, Passenger> passengers = new LinkedHashMap<>();
    private final LinkedHashMap<Integer, TransportPass> passes = new LinkedHashMap<>();
    private final HashMap<String,Integer> emailIndex = new HashMap<>();
    private final HashMap<Integer,ArrayList<Integer>> passengerPassIndex = new HashMap<>();
    private final ArrayList<PassTransaction> history = new ArrayList<>();
    private int nextPassenger = 1001, nextPass = 5001, nextTransaction = 1;

    public PassManager(Path directory) throws IOException { this(directory,Clock.systemDefaultZone()); }
    public PassManager(Path directory, Clock clock) throws IOException {
        this.clock=Objects.requireNonNull(clock); files=new FileManager(directory);
        FileManager.Data d=files.load();
        for(Passenger p:d.passengers){passengers.put(p.getId(),p);emailIndex.put(p.getEmail(),p.getId());nextPassenger=Math.max(nextPassenger,p.getId()+1);}
        for(TransportPass p:d.passes){passes.put(p.getId(),p);index(p);nextPass=Math.max(nextPass,p.getId()+1);}
        for(PassTransaction t:d.history){history.add(t);nextTransaction=Math.max(nextTransaction,t.getId()+1);}
    }
    public LocalDate today(){return LocalDate.now(clock);}
    public Path dataFile(){return files.getFile();}
    public List<Passenger> getPassengers(){return List.copyOf(passengers.values());}
    public List<TransportPass> getPasses(){return List.copyOf(passes.values());}
    public List<PassTransaction> getHistory(){return List.copyOf(history);}
    public Passenger findPassenger(int id){Passenger p=passengers.get(id);if(p==null)throw new IllegalArgumentException("Passenger P-"+id+" not found.");return p;}
    public TransportPass findPass(int id){TransportPass p=passes.get(id);if(p==null)throw new IllegalArgumentException("Pass T-"+id+" not found.");return p;}
    public List<TransportPass> passesFor(int passengerId){
        findPassenger(passengerId);
        return passengerPassIndex.getOrDefault(passengerId,new ArrayList<>()).stream().map(passes::get).toList();
    }
    public List<Passenger> searchPassengers(String query){
        String q=query.strip().toLowerCase(Locale.ROOT);
        return passengers.values().stream().filter(p->p.getName().toLowerCase(Locale.ROOT).contains(q)||p.getEmail().contains(q)||p.getPhone().contains(q)||String.valueOf(p.getId()).equals(q)||("p-"+p.getId()).equals(q)).toList();
    }
    public List<PassTransaction> historyFor(int passengerId){findPassenger(passengerId);return history.stream().filter(h->h.getPassengerId()==passengerId).toList();}
    public List<TransportPass> passesWithStatus(PassStatus status){LocalDate d=today();return passes.values().stream().filter(p->p.getStatus(d)==status).toList();}
    public BigDecimal totalFares(){return history.stream().map(PassTransaction::getFare).reduce(new BigDecimal("0.00"),BigDecimal::add);}

    public Passenger registerPassenger(String name,String email,String phone,String institution,String studentId){
        Passenger p=new Passenger(nextPassenger,name,email,phone,institution,studentId);
        uniqueEmail(p);
        LinkedHashMap<Integer,Passenger> updated=new LinkedHashMap<>(passengers);updated.put(p.getId(),p);
        save(updated,passes,history);
        passengers.put(p.getId(),p);emailIndex.put(p.getEmail(),p.getId());nextPassenger++;
        return p;
    }
    public Passenger updatePassenger(int id,String name,String email,String phone,String institution,String studentId){
        Passenger old=findPassenger(id); Passenger p=new Passenger(id,name,email,phone,institution,studentId);uniqueEmail(p);
        LinkedHashMap<Integer,Passenger> updated=new LinkedHashMap<>(passengers);updated.put(id,p);
        LinkedHashMap<Integer,TransportPass> updatedPasses=new LinkedHashMap<>(passes);
        for(TransportPass pass:passesFor(id))updatedPasses.put(pass.getId(),pass.withPassenger(p));
        save(updated,updatedPasses,history);
        passengers.put(id,p);emailIndex.remove(old.getEmail());emailIndex.put(p.getEmail(),id);passes.clear();passes.putAll(updatedPasses);
        return p;
    }
    public TransportPass applyForPass(int passengerId,PassType type,LocalDate start){
        Passenger p=findPassenger(passengerId);Objects.requireNonNull(type);
        if(start==null || start.isBefore(today()) || start.isAfter(today().plusDays(90)))
            throw new IllegalArgumentException("Choose a start date from today through the next 90 days.");
        TransportPass pass=switch(type){case MONTHLY->new MonthlyPass(nextPass,p,start);case STUDENT->new StudentPass(nextPass,p,start);};
        if(!pass.isEligible(p))throw new IllegalArgumentException(pass.getEligibilityDescription());
        checkOverlap(pass,-1);
        PassTransaction t=new PassTransaction(nextTransaction,pass.getId(),passengerId,PassTransaction.Action.APPLICATION,type,today(),start,pass.getEndDate(),pass.getFare());
        commitPass(pass,t);nextPass++;index(pass);return pass;
    }
    public TransportPass renewPass(int passId){
        TransportPass old=findPass(passId);LocalDate today=today();
        TransportPass renewed=old.renew(today);checkOverlap(renewed,passId);
        LocalDate extensionStart=old.getEndDate().isBefore(today)?today:old.getEndDate().plusDays(1);
        PassTransaction t=new PassTransaction(nextTransaction,passId,old.getPassenger().getId(),PassTransaction.Action.RENEWAL,old.getType(),today,extensionStart,renewed.getEndDate(),renewed.getFare());
        commitPass(renewed,t);return renewed;
    }
    private void uniqueEmail(Passenger p){Integer existing=emailIndex.get(p.getEmail());if(existing!=null&&existing!=p.getId())throw new IllegalArgumentException("This email is already registered.");}
    private void index(TransportPass p){passengerPassIndex.computeIfAbsent(p.getPassenger().getId(),k->new ArrayList<>()).add(p.getId());}
    private void checkOverlap(TransportPass candidate,int ignoreId){
        for(TransportPass p:passesFor(candidate.getPassenger().getId()))
            if(p.getId()!=ignoreId && p.overlaps(candidate.getStartDate(),candidate.getEndDate()))
                throw new IllegalArgumentException("Overlapping pass T-"+p.getId()+" exists ("+p.getStartDate()+" to "+p.getEndDate()+"). Only one pass may cover any date.");
    }
    private void commitPass(TransportPass p,PassTransaction t){
        LinkedHashMap<Integer,TransportPass> updated=new LinkedHashMap<>(passes);updated.put(p.getId(),p);
        ArrayList<PassTransaction> h=new ArrayList<>(history);h.add(t);
        save(passengers,updated,h);passes.put(p.getId(),p);history.add(t);nextTransaction++;
    }
    private void save(Map<Integer,Passenger> people,Map<Integer,TransportPass> passRecords,List<PassTransaction> transactions){
        try{files.save(people.values(),passRecords.values(),transactions);}
        catch(IOException e){throw new UncheckedIOException("Could not save records. No changes were committed: "+e.getMessage(),e);}
    }
}
