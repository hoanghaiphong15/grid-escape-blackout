import javax.sound.sampled.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Optional original WAV cues. Audio never blocks the EDT; unavailable devices stay silent. */
public final class GameAudio implements AutoCloseable {
    private final Map<String,Clip> clips=new HashMap<>();
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(3),r->{Thread t=new Thread(r,"blackout-audio");t.setDaemon(true);return t;},new ThreadPoolExecutor.DiscardPolicy());
    private long run=-1,event=-1;
    private volatile boolean ready,closed;
    public void start(){worker.execute(()->{
        for(String name:new String[]{"core","hack","alert","hit","win","warning","unlock","busy","lure","lockdown"}){
            if(closed)return;
            try(InputStream raw=GameAudio.class.getResourceAsStream("/audio/"+name+".wav")){
                if(raw==null)continue;
                try(AudioInputStream in=AudioSystem.getAudioInputStream(new BufferedInputStream(raw))){
                    Clip clip=AudioSystem.getClip();clip.open(in);clips.put(name,clip);
                }
            }catch(Exception ignored){break;}
        }ready=true;
    });}
    public void update(GameModel model,boolean muted){
        if(run!=model.runId){run=model.runId;event=model.eventSequence;return;}
        if(event==model.eventSequence)return;event=model.eventSequence;
        if(muted||!ready||closed)return;
        String name=switch(model.event){
            case CORE->"core";case HACK->"hack";case DETECTED->"alert";case HIT,LOSE->"hit";
            case WIN->"win";case WARNING->"warning";case LURE->"lure";
            case EXIT->model.level.stage==Mission.FINAL?"lockdown":"unlock";
            case BLOCKED->"busy";default->null;
        };
        if(name==null)return;worker.execute(()->{Clip clip=clips.get(name);if(clip!=null){clip.stop();clip.setFramePosition(0);clip.start();}});
    }
    public void close(){if(closed)return;closed=true;worker.getQueue().clear();worker.execute(()->{for(Clip clip:clips.values()){clip.stop();clip.close();}clips.clear();});worker.shutdown();}
}
