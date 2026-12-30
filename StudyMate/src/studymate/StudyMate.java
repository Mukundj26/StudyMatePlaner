package studymate;
import static studymate.Planner.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

// Swing view and event handlers. Planner.java handles the data.
public class StudyMate extends JPanel {
    static final Color INK=new Color(0x20243E), GRAY=new Color(0x626981), BG=new Color(0xF4F5FB),
        PURPLE=new Color(0x5C47D9), LIGHT=new Color(0xECE9FF), WHITE=Color.WHITE,
        GREEN=new Color(0x087E70), ROSE=new Color(0xBF455F);
    static final String[] pages={"Dashboard","Subjects","Timetable","Tasks","Assignments","Exams","Focus timer","My profile"};
    static final Color[] hues={PURPLE,GREEN,new Color(0xE99048),new Color(0x4381CF),ROSE};
    final Planner data;
    int page=0, week=0;
    LocalDate today=LocalDate.now();
    boolean running,rest;
    int seconds=1500;
    long end;
    JLabel clock,sideTime;
    final Timer timer=new Timer(500,e->tick());
    StudyMate(Planner p){
        super(new BorderLayout()); data=p; showPage(0);
    }
    static void smooth(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
    }
    static JPanel panel(LayoutManager layout){
        JPanel p=new JPanel(layout); p.setOpaque(false); return p;
    }
    static JPanel card(Color color,int pad){
        JPanel p=new JPanel(new BorderLayout(12,6)){
            protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create(); smooth(g);
                g.setColor(color); g.fillRoundRect(0,0,getWidth(),getHeight(),22,22); g.dispose();
            }
        };
        p.setOpaque(false); p.setBorder(new EmptyBorder(pad,pad,pad,pad)); return p;
    }
    static JLabel label(String s,int size,Color c,boolean bold){
        JLabel l=new JLabel(); l.putClientProperty("html.disable",true); l.setText(s);
        l.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size)); l.setForeground(c);
        l.setToolTipText(s); return l;
    }
    static JPanel pair(String a,String b){
        JPanel p=panel(new GridLayout(2,1,0,4));
        p.add(label(a,15,INK,true)); p.add(label(b,13,GRAY,false)); return p;
    }
    static JButton button(String s,Color bg,Color fg,Runnable action){
        JButton b=new JButton(s){
            protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create(); smooth(g);
                g.setColor(getModel().isRollover()||getModel().isPressed()?bg.darker():bg);
                g.fillRoundRect(0,0,getWidth(),getHeight(),14,14);g.dispose();super.paintComponent(graphics);
            }
        };
        b.setForeground(fg); b.setContentAreaFilled(false); b.setOpaque(false);
        b.setFont(new Font("SansSerif",Font.BOLD,13)); b.setBorder(new EmptyBorder(10,14,10,14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.addActionListener(e->action.run()); return b;
    }
    static JButton primary(String s,Runnable r){return button(s,PURPLE,WHITE,r);}
    static JButton soft(String s,Runnable r){return button(s,LIGHT,PURPLE,r);}
    static JPanel actions(Component... items){
        JPanel p=panel(new FlowLayout(FlowLayout.RIGHT,6,2)); for(Component c:items)p.add(c); return p;
    }
    static JPanel column(){
        JPanel p=panel(null); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); return p;
    }
    static void put(JPanel p,JComponent c,int height){
        c.setAlignmentX(0); c.setMaximumSize(new Dimension(4000,height));
        c.setPreferredSize(new Dimension(300,height)); c.setMinimumSize(new Dimension(0,height));
        p.add(c); p.add(Box.createVerticalStrut(12));
    }
    void showPage(int index){
        page=index; removeAll(); setBackground(BG);
        JPanel side=column(); side.setBackground(INK);side.setOpaque(true);
        side.setPreferredSize(new Dimension(208,600));side.setBorder(new EmptyBorder(26,16,18,16));
        put(side,label("  StudyMate",24,WHITE,true),44);
        side.add(Box.createVerticalStrut(22));
        for(int i=0;i<pages.length;i++){
            int id=i;
            JButton b=button(pages[i],i==page?PURPLE:INK,i==page?WHITE:new Color(0xD2D5E9),()->showPage(id));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setIcon(new NavIcon(i)); b.setIconTextGap(14); put(side,b,42);
        }
        side.add(Box.createVerticalGlue());
        sideTime=label(timerText(),13,WHITE,true);put(side,sideTime,26);
        add(side,BorderLayout.WEST);
        JPanel main=panel(new BorderLayout(0,16));main.setBorder(new EmptyBorder(24,28,18,28));
        JPanel head=panel(new BorderLayout());
        head.add(label(pages[page],25,INK,true));
        if(page==0) head.add(label(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),14,GRAY,false),"East");
        if(page>=1&&page<=5) head.add(primary("+  Add "+TYPES[page-1].toLowerCase(),()->edit(page-1,null,today)),"East");
        main.add(head,"North");
        JPanel body=column();
        if(page==0) dashboard(body);
        else if(page==2) timetable(body);
        else if(page==6) focus(body);
        else if(page==7) profile(body);
        else {
            List<Entry> items=data.list(page-1);
            if(items.isEmpty()) put(body,empty("Add your first "+TYPES[page-1].toLowerCase()+" using the button above."),84);
            int n=0; for(Entry e:items) put(body,row(e,n++),92);
        }
        JScrollPane scroll=new JScrollPane(body,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);scroll.getViewport().setBackground(BG);scroll.getVerticalScrollBar().setUnitIncrement(22);
        main.add(scroll);add(main);revalidate();repaint();
    }
    JPanel empty(String text){
        JPanel p=card(WHITE,20);p.add(label(text,14,GRAY,false));return p;
    }
    JPanel stat(String name,String value,Color c){
        JPanel p=card(WHITE,16);p.add(label(name,13,GRAY,true),"North");p.add(label(value,23,c,true));return p;
    }
    void dashboard(JPanel body){
        JPanel hero=card(PURPLE,22);
        JPanel text=panel(new GridLayout(3,1,0,4));
        text.add(label("Hello, "+data.name.split(" ")[0]+"!",25,WHITE,true));
        text.add(label(data.suggestion(),15,WHITE,false));
        JPanel links=panel(new FlowLayout(FlowLayout.LEFT,0,0));
        links.add(button("+  New task",WHITE,PURPLE,()->edit(TASK,null,today)));
        links.add(Box.createHorizontalStrut(10));links.add(button("Focus timer",new Color(0x4432AF),WHITE,()->showPage(6)));
        text.add(links);hero.add(text);hero.add(new Books(),"East");put(body,hero,164);
        List<Entry> tasks=data.list(TASK,ASSIGNMENT);
        long done=tasks.stream().filter(e->e.done).count();
        List<Entry> subjects=data.list(SUBJECT);
        JPanel stats=panel(new GridLayout(1,3,14,0));
        stats.add(stat("Tasks & assignments",done+" / "+tasks.size()+" done",PURPLE));
        stats.add(stat("Focus today",data.focus.getOrDefault(today,0)+" min",GREEN));
        stats.add(stat("Study streak",data.streak()+" days",new Color(0xB86012)));
        put(body,stats,94);
        JPanel grid=panel(new GridLayout(1,2,14,0));
        JPanel plan=card(WHITE,18), progress=card(WHITE,18);
        plan.add(label("Today's plan",18,INK,true),"North");
        progress.add(label("Subject progress",18,INK,true),"North");
        JPanel left=column(),right=column();
        int n=0;
        for(Entry e:data.list(SESSION,TASK,ASSIGNMENT,EXAM)){
            if(e.done || e.date.isAfter(today) || (e.type==SESSION&&e.date.isBefore(today)))continue;
            if(n++==3)break;
            JPanel line=panel(new BorderLayout(8,0));
            line.add(pair(e.title,(e.date.isBefore(today)?"Overdue  /  ":"")+TYPES[e.type]+"  "+(e.type==SESSION?e.time:"")));
            line.add(soft("View",()->showPage(e.type+1)),"East");put(left,line,42);
        }
        if(n==0)put(left,label("No pending items for today.",14,GRAY,false),40);
        n=0;for(Entry e:subjects){if(n==3)break;put(right,progress(e,n++),42);}
        if(n==0)put(right,label("Add a subject to track topics.",14,GRAY,false),40);
        plan.add(left);progress.add(right);
        plan.add(soft("Open timetable",()->showPage(2)),"South");
        progress.add(soft("Manage subjects",()->showPage(1)),"South");
        grid.add(plan);grid.add(progress);put(body,grid,282);
        String exam=data.list(EXAM).stream().filter(e->!e.done&&!e.date.isBefore(today)).findFirst()
            .map(e->e.title+"  /  "+countdown(e)).orElse("No upcoming exams");
        JPanel next=card(WHITE,12);next.add(label("Next exam     "+exam,14,INK,true));
        next.add(soft("Exams",()->showPage(5)),"East");put(body,next,62);
    }
    JPanel progress(Entry e,int n){
        JPanel p=panel(new BorderLayout(8,6));Color c=hues[n%hues.length];
        p.add(label(e.title,14,INK,true));p.add(label(e.percent()+"%",14,c,true),"East");
        JProgressBar bar=new JProgressBar();bar.setValue(e.percent());bar.setForeground(c);bar.setBackground(BG);
        bar.setBorderPainted(false);bar.setPreferredSize(new Dimension(30,8));p.add(bar,"South");return p;
    }
    String countdown(Entry e){
        long d=ChronoUnit.DAYS.between(today,e.date);
        return d<0?"Past":d==0?"Today":d==1?"Tomorrow":d+" days left";
    }
    JPanel row(Entry e,int n){
        JPanel p=card(WHITE,14);
        if(e.type==SUBJECT){
            p.add(progress(e,n));
            p.add(label(e.completed+" of "+e.total+" topics"+(e.score<0?"":"     Test: "+e.score+"%"+(e.score<50?"  /  Needs practice":"")),12,GRAY,false),"South");
        } else {
            String detail=e.type==SESSION?e.time+"  /  "+e.minutes+" min":e.date+"  /  "+(e.type==EXAM?countdown(e):PRIORITIES[e.priority]+" priority");
            if(!e.subject.isEmpty())detail+="  /  "+e.subject;
            if(!e.done&&e.date.isBefore(today)&&(e.type==TASK||e.type==ASSIGNMENT))detail="Overdue  /  "+detail;
            p.add(pair((e.done?"Done  /  ":"")+e.title,detail));
        }
        JButton toggle=e.type==SUBJECT?soft("+ Topic",()->{e.completed++;save();}):
            soft(e.done?"Undo":"Done",()->{e.done=!e.done;save();});
        if(e.type==SUBJECT)toggle.setEnabled(e.completed<e.total);
        p.add(actions(toggle,soft("Edit",()->edit(e.type,e,e.date)),button("Delete",new Color(0xFCEBF0),ROSE,()->{
            if(JOptionPane.showConfirmDialog(this,"Delete this "+TYPES[e.type].toLowerCase()+"?"+(e.type==SUBJECT?" Linked items will be kept without a subject.":""),"Confirm",JOptionPane.YES_NO_OPTION)==0){
                data.entries.remove(e);
                if(e.type==SUBJECT)for(Entry item:data.entries)if(item.subject.equals(e.title))item.subject="";
                save();
            }
        })),"East");return p;
    }
    void timetable(JPanel body){
        LocalDate monday=today.with(DayOfWeek.MONDAY).plusWeeks(week);
        put(body,actions(soft("Previous",()->{week--;showPage(2);}),soft("This week",()->{week=0;showPage(2);}),soft("Next",()->{week++;showPage(2);})),42);
        for(int i=0;i<7;i++){
            LocalDate day=monday.plusDays(i);
            JPanel head=panel(new BorderLayout());
            head.add(label(day.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy"))+(day.equals(today)?"   /   Today":""),15,day.equals(today)?PURPLE:INK,true));
            head.add(soft("+ Session",()->edit(SESSION,null,day)),"East");put(body,head,38);
            data.list(SESSION).stream().filter(e->e.date.equals(day)).sorted(java.util.Comparator.comparing(e->e.time))
                .forEach(e->put(body,row(e,0),76));
        }
    }
    static void field(JPanel form,String name,JComponent input){
        form.add(label(name,13,INK,true));form.add(input);
    }
    static JSpinner number(int value,int min,int max){
        return new JSpinner(new SpinnerNumberModel(value,min,max,1));
    }
    void edit(int type,Entry old,LocalDate date){
        Entry src=old==null?new Entry(type):old;
        JPanel form=panel(new GridLayout(0,2,10,10));
        JTextField title=new JTextField(src.title,18),day=new JTextField(date.toString()),time=new JTextField(src.time.toString());
        JSpinner total=number(src.total,1,9999),complete=number(src.completed,0,9999),score=number(src.score,-1,100),minutes=number(src.minutes,1,1440);
        JComboBox<String> subject=new JComboBox<>(),priority=new JComboBox<>(PRIORITIES);
        subject.addItem("");for(Entry s:data.list(SUBJECT))subject.addItem(s.title);
        subject.setSelectedItem(src.subject);priority.setSelectedIndex(src.priority);
        field(form,type==SUBJECT?"Subject name":"Title",title);
        if(type==SUBJECT){
            field(form,"Total topics",total);field(form,"Completed topics",complete);field(form,"Test % (-1 if unknown)",score);
        } else {
            field(form,"Subject (optional)",subject);field(form,"Date (YYYY-MM-DD)",day);
            if(type==SESSION){field(form,"Start time (HH:mm)",time);field(form,"Duration in minutes",minutes);}
            if(type==TASK||type==ASSIGNMENT)field(form,"Priority",priority);
        }
        while(JOptionPane.showConfirmDialog(this,form,(old==null?"Add ":"Edit ")+TYPES[type],JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==0){
            try{
                Entry e=new Entry(type);e.title=title.getText().strip();e.done=src.done;
                e.subject=(String)subject.getSelectedItem();e.priority=priority.getSelectedIndex();
                e.date=LocalDate.parse(day.getText().strip());e.time=LocalTime.parse(time.getText().strip());
                for(JSpinner spin:new JSpinner[]{total,complete,score,minutes})spin.commitEdit();
                e.completed=(int)complete.getValue();e.total=(int)total.getValue();e.score=(int)score.getValue();e.minutes=(int)minutes.getValue();
                data.replace(old,e);
                if(type==SESSION)week=(int)ChronoUnit.WEEKS.between(today.with(DayOfWeek.MONDAY),e.date.with(DayOfWeek.MONDAY));
                save();return;
            }catch(DateTimeException ex){message("Use a valid date and 24-hour time, for example 2027-01-15 and 09:30.");}
            catch(java.text.ParseException ex){message("Check the numeric values.");}
            catch(IllegalArgumentException ex){message(ex.getMessage());}
        }
    }
    void profile(JPanel body){
        JPanel p=card(WHITE,26),form=panel(new GridLayout(0,2,12,12));
        JTextField name=new JTextField(data.name),roll=new JTextField(data.roll),dept=new JTextField(data.department),sem=new JTextField(data.semester);
        field(form,"Name",name);field(form,"Roll number",roll);field(form,"Department",dept);field(form,"Semester",sem);
        p.add(form);p.add(actions(primary("Save profile",()->{
            if(name.getText().isBlank()){message("Enter your name.");return;}
            data.name=name.getText().strip();data.roll=roll.getText();data.department=dept.getText();data.semester=sem.getText();
            page=0;save();
        })),"South");put(body,p,298);
        put(body,empty("Your planner is stored on this computer. Focus sessions count toward your streak."),70);
    }
    String timeLeft(){return String.format("%02d:%02d",seconds/60,seconds%60);}
    String timerText(){return running?(rest?"Break   ":"Focus   ")+timeLeft():"";}
    void focus(JPanel body){
        JPanel p=card(WHITE,36);
        JLabel title=label(rest?"5-minute break":"25-minute focus session",19,PURPLE,true);
        title.setHorizontalAlignment(0);p.add(title,"North");
        clock=label(timeLeft(),84,INK,true);clock.setHorizontalAlignment(0);p.add(clock);
        JPanel controls=actions(primary(running?"Pause":"Start",()->{
            if(!running)end=System.nanoTime()+seconds*1000000000L;
            running=!running;showPage(6);
        }),soft("Reset",()->{running=false;seconds=rest?300:1500;showPage(6);}),
        soft(rest?"Switch to focus":"Switch to break",()->{running=false;rest=!rest;seconds=rest?300:1500;showPage(6);}));
        ((FlowLayout)controls.getLayout()).setAlignment(FlowLayout.CENTER);p.add(controls,"South");put(body,p,335);
        put(body,empty("Completed focus sessions count toward your daily total. Keep StudyMate open while studying."),76);
    }
    void tick(){
        if(!today.equals(LocalDate.now())){today=LocalDate.now();showPage(page);reminders();}
        if(!running)return;
        seconds=(int)Math.max(0,(end-System.nanoTime()+999999999L)/1000000000L);
        if(seconds==0){
            running=false;if(!rest)data.focus.merge(today,25,Integer::sum);
            rest=!rest;seconds=rest?300:1500;save();
            message(rest?"Focus complete! Start your 5-minute break when ready.":"Break complete! Ready to study?");
        } else {sideTime.setText(timerText());if(page==6)clock.setText(timeLeft());}
    }
    void reminders(){
        long due=data.list(TASK,ASSIGNMENT,EXAM).stream().filter(e->!e.done&&!e.date.isAfter(today.plusDays(1))&&!e.date.isBefore(today)).count();
        if(due>0)message("Items due today or tomorrow: "+due+". Check Tasks, Assignments and Exams.");
    }
    void message(String text){JOptionPane.showMessageDialog(this,text,"StudyMate",JOptionPane.INFORMATION_MESSAGE);}
    void save(){
        try{data.save();}catch(java.io.IOException ex){message("Could not save changes: "+ex.getMessage());}
        showPage(page);
    }
    static class Books extends JComponent {
        Books(){setPreferredSize(new Dimension(205,110));}
        protected void paintComponent(Graphics graphics){
            Graphics2D g=(Graphics2D)graphics.create();smooth(g);
            g.setColor(new Color(0x7967E9));g.fillOval(40,0,119,119);
            g.setColor(new Color(0x4432AF));g.fillOval(20,100,165,10);
            for(int i=0;i<3;i++){
                int x=new int[]{36,51,32}[i],y=81-i*23;
                g.setColor(new Color(new int[]{0xFFB479,0x67D8C6,0xFFD879}[i]));g.fillRoundRect(x,y,115,23,10,10);
                g.setColor(WHITE);g.fillRoundRect(x+12,y+4,103,15,7,7);
                g.setColor(new Color(0xDADBF6));g.drawLine(x+24,y+11,x+110,y+11);
            }
            g.setColor(new Color(0xEF6781));g.fillPolygon(new int[]{105,117,117,111,105},new int[]{46,46,68,62,68},5);
            g.setColor(WHITE);g.setStroke(new BasicStroke(3));
            for(int[] pt:new int[][]{{18,56},{168,21},{77,14},{182,84}}){
                g.drawLine(pt[0]-4,pt[1],pt[0]+4,pt[1]);g.drawLine(pt[0],pt[1]-4,pt[0],pt[1]+4);
            }g.dispose();
        }
    }
    static class NavIcon implements Icon {
        int i;NavIcon(int i){this.i=i;}
        public int getIconWidth(){return 18;}public int getIconHeight(){return 18;}
        public void paintIcon(Component c,Graphics graphics,int x,int y){
            Graphics2D g=(Graphics2D)graphics.create();smooth(g);g.translate(x,y);g.setColor(c.getForeground());g.setStroke(new BasicStroke(1.6f));
            switch(i){
                case 0 -> {for(int a:new int[]{1,10})for(int b:new int[]{1,10})g.drawRoundRect(a,b,6,6,2,2);}
                case 1 -> {g.drawRect(2,2,14,14);g.drawLine(6,2,6,16);}
                case 2 -> {g.drawRect(1,3,16,13);g.drawLine(1,7,17,7);g.drawLine(5,1,5,5);g.drawLine(13,1,13,5);}
                case 3 -> {g.drawOval(1,1,16,16);g.drawLine(5,9,8,12);g.drawLine(8,12,13,6);}
                case 4 -> {g.drawRect(3,1,12,16);for(int a=5;a<=13;a+=4)g.drawLine(6,a,12,a);}
                case 5 -> {g.drawPolygon(new int[]{1,12,16,5,1},new int[]{16,1,5,16,16},5);g.drawLine(10,4,14,8);}
                case 6 -> {g.drawOval(1,1,16,16);g.drawLine(9,4,9,10);g.drawLine(9,10,13,10);}
                case 7 -> {g.drawOval(6,1,6,6);g.drawArc(2,10,14,13,0,180);}
            }g.dispose();
        }
    }
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            try{
                Planner p=new Planner(Path.of(System.getProperty("user.home"),".studymate","planner.properties"));
                JFrame frame=new JFrame("StudyMate | Study planner");StudyMate app=new StudyMate(p);
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setContentPane(app);
                frame.setMinimumSize(new Dimension(940,650));frame.setSize(1140,820);frame.setLocationRelativeTo(null);
                frame.setVisible(true);app.timer.start();app.reminders();
            }catch(Exception ex){JOptionPane.showMessageDialog(null,"Cannot open planner: "+ex);}
        });
    }
}
