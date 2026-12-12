import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Only completed runs are saved. Each field is a separate personal best. */
final class Campaign {
    static final int COUNT=Mission.values().length;
    private final LevelDefinition[] levels=new LevelDefinition[COUNT];
    final int[] stars=new int[COUNT],scores=new int[COUNT];
    final long[] times=new long[COUNT];
    private final Path file;
    int selected;
    boolean saveError;
    Campaign(Path file)throws IOException{
        this.file=file;
        for(var stage:Mission.values())levels[stage.ordinal()]=LevelLoader.load(stage);
        if(file!=null&&Files.isRegularFile(file)){
            Properties p=new Properties();
            try(InputStream in=Files.newInputStream(file)){
                p.load(in);
                for(int i=0;i<COUNT;i++){
                    String entry=p.getProperty(levels[i].stage.file);
                    if(entry==null)break;
                    String[] data=entry.split(",");
                    if(data.length!=3)throw new IllegalArgumentException();
                    int medals=Integer.parseInt(data[0]),score=Integer.parseInt(data[1]);
                    long time=Long.parseLong(data[2]);
                    if(medals<1||medals>3||score<0||time<=0||time>levels[i].timeLimitMs)throw new IllegalArgumentException();
                    stars[i]=medals;scores[i]=score;times[i]=time;
                }
            }catch(IOException|IllegalArgumentException ex){saveError=true;}
        }
        selected=Math.min(cleared(),COUNT-1);
    }
    int cleared(){int i=0;while(i<COUNT&&stars[i]>0)i++;return i;}
    boolean open(int i){return i>=0&&i<COUNT&&(i==0||stars[i-1]>0);}
    LevelDefinition level(int i){return levels[i];}
    int total(){return Arrays.stream(stars).sum();}
    void finish(GameModel m){
        int i=m.level.stage.ordinal();
        if(m.phase!=GameModel.Phase.WON||!open(i)||levels[i]!=m.level)return;
        stars[i]=Math.max(stars[i],m.stars());scores[i]=Math.max(scores[i],m.score);
        times[i]=times[i]==0?m.elapsedMs:Math.min(times[i],m.elapsedMs);
        if(file==null)return;
        Properties p=new Properties();
        for(int j=0;j<COUNT;j++)if(stars[j]>0)p.setProperty(levels[j].stage.file,stars[j]+","+scores[j]+","+times[j]);
        try{
            Path dir=file.toAbsolutePath().getParent();Files.createDirectories(dir);
            Path tmp=Files.createTempFile(dir,"run-",".tmp");
            try{
                try(OutputStream out=Files.newOutputStream(tmp)){p.store(out,"BLACKOUT 04 - stars,score,elapsedMs");}
                try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
                saveError=false;
            }finally{Files.deleteIfExists(tmp);}
        }catch(IOException|SecurityException e){saveError=true;}
    }
}
