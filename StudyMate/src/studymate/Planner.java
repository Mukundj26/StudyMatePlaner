package studymate;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

// All planner data stays in a single local file.
class Planner {
    static final int SUBJECT=0, SESSION=1, TASK=2, ASSIGNMENT=3, EXAM=4;
    static final String[] TYPES={"Subject","Study session","Task","Assignment","Exam"};
    static final String[] PRIORITIES={"High","Medium","Low"};
    static class Entry {
        int type, priority=1, completed, total=5, minutes=45, score=-1;
        String title="", subject="";
        LocalDate date=LocalDate.now();
        LocalTime time=LocalTime.of(9,0);
        boolean done;
        Entry(int type) { this.type=type; }
        int percent(){ return (int)Math.round(100.0*completed/total); }
    }
    String name="Student", roll="", department="", semester="";
    final ArrayList<Entry> entries=new ArrayList<>();
    final TreeMap<LocalDate,Integer> focus=new TreeMap<>();
    final Path file;
    Planner(Path file) throws IOException {
        this.file=file;
        if(!Files.exists(file)) return;
        Properties p=new Properties();
        try(InputStream in=Files.newInputStream(file)){p.load(in);}
        name=p.getProperty("name"); roll=p.getProperty("roll");
        department=p.getProperty("department"); semester=p.getProperty("semester");
        for(String key:p.stringPropertyNames())
            if(key.startsWith("focus.")) focus.put(LocalDate.parse(key.substring(6)),Integer.parseInt(p.getProperty(key)));
        for(int i=0;i<Integer.parseInt(p.getProperty("count"));i++){
            String k=i+".";
            String[] v=p.getProperty(k+"data").split(",");
            Entry e=new Entry(Integer.parseInt(v[0]));
            e.date=LocalDate.parse(v[1]); e.time=LocalTime.parse(v[2]);
            e.priority=Integer.parseInt(v[3]); e.completed=Integer.parseInt(v[4]);
            e.total=Integer.parseInt(v[5]); e.minutes=Integer.parseInt(v[6]);
            e.done=Boolean.parseBoolean(v[7]); e.score=Integer.parseInt(v[8]);
            e.title=p.getProperty(k+"title"); e.subject=p.getProperty(k+"subject");
            entries.add(e);
        }
    }
    void save() throws IOException {
        Properties p=new Properties();
        p.setProperty("name",name); p.setProperty("roll",roll);
        p.setProperty("department",department); p.setProperty("semester",semester);
        p.setProperty("count",""+entries.size());
        focus.forEach((day,min)->p.setProperty("focus."+day,""+min));
        for(int i=0;i<entries.size();i++){
            Entry e=entries.get(i);
            p.setProperty(i+".title",e.title); p.setProperty(i+".subject",e.subject);
            p.setProperty(i+".data",e.type+","+e.date+","+e.time+","+e.priority+","+e.completed+","+e.total+","+e.minutes+","+e.done+","+e.score);
        }
        Files.createDirectories(file.getParent());
        Path temp=Files.createTempFile(file.getParent(),"planner",".tmp");
        try(OutputStream out=Files.newOutputStream(temp)){p.store(out,"StudyMate");}
        Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
    }
    List<Entry> list(int... types){
        return entries.stream().filter(e->Arrays.stream(types).anyMatch(t->t==e.type))
            .sorted(Comparator.comparing((Entry e)->e.done).thenComparing(e->e.date)
            .thenComparingInt(e->e.priority).thenComparing(e->e.time)).toList();
    }
    void replace(Entry old,Entry e){
        if(e.title.isBlank()) throw new IllegalArgumentException("Enter a name or title.");
        if(e.type==SUBJECT){
            if(e.completed>e.total) throw new IllegalArgumentException("Completed topics exceed the total.");
            for(Entry s:list(SUBJECT)) if(s!=old && s.title.equalsIgnoreCase(e.title))
                throw new IllegalArgumentException("This subject already exists.");
            if(old!=null) for(Entry item:entries) if(item.subject.equals(old.title)) item.subject=e.title;
        }
        if(old==null) entries.add(e); else entries.set(entries.indexOf(old),e);
    }
    int streak(){
        LocalDate day=LocalDate.now();
        if(!focus.containsKey(day)) day=day.minusDays(1);
        int n=0;
        while(focus.containsKey(day)){n++;day=day.minusDays(1);}
        return n;
    }
    String suggestion(){
        for(Entry e:list(TASK,ASSIGNMENT,EXAM))
            if(!e.done && !e.date.isBefore(LocalDate.now()) && !e.date.isAfter(LocalDate.now().plusDays(3)))
                return (e.type==EXAM?"Review for ":"To do: ")+e.title;
        return list(SUBJECT).stream().filter(e->e.completed<e.total)
            .min(Comparator.comparingInt(Entry::percent)).map(e->"Next up: "+e.title)
            .orElse("Choose one small goal for today.");
    }
}
