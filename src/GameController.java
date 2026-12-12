import java.util.*;

/** Owns game time and keyboard state. A pulse is supplied by Swing or a test harness. */
public final class GameController {
    private LevelDefinition level;
    final Campaign campaign;
    GameModel model;
    GamePathScheduler scheduler=new GamePathScheduler();
    private final LinkedHashMap<Integer,Integer> held=new LinkedHashMap<>();
    private int bufferedDirection=-1;
    private boolean interactRequested;
    public static final int STEP_MS=20;
    private long runSequence=1,lastNanos=-1,timeRemainderNanos,accumulatorMs;
    long droppedSimulationMs,pulses;
    double lastPulseMs,frameP95Ms;
    private final double[] pulseSamples=new double[3600];
    private int sampleCount,sampleIndex;
    boolean inspector;
    GateTrace comparison;
    int pinned=-1;
    GateTrace.Pair lastSwitch(){
        return comparison!=null&&comparison.valid(model)&&comparison.done()?comparison.best:null;
    }
    int selected(){
        if(pinned>=0&&pinned<model.enemies.size())return pinned;
        var last=lastSwitch();
        if(last!=null)return last.agent();
        for(var e:model.enemies)if(e.brain==GameModel.Brain.CHASE)return e.id;
        return model.enemies.isEmpty()?-1:0;
    }
    private void useRelay(){
        var snapshot=model.nearbyTerminal()>=0&&model.simulationMs>=model.hackReadyAt?new GateTrace(model):null;
        if(model.hack()&&snapshot!=null){
            snapshot.committed(model);comparison=snapshot;pinned=-1;
        }
    }
    boolean reducedMotion,muted;
    public GameController(LevelDefinition level){this.level=Objects.requireNonNull(level);campaign=null;model=new GameModel(level,runSequence);}
    GameController(Campaign campaign){
        this.campaign=Objects.requireNonNull(campaign);
        level=campaign.level(campaign.selected);model=new GameModel(level,runSequence);
    }
    void list(){
        if(campaign==null||model.phase==GameModel.Phase.RUNNING)return;
        if(model.phase!=GameModel.Phase.MENU&&model.phase!=GameModel.Phase.SELECT)
            campaign.selected=model.level.stage.ordinal();
        model.phase=GameModel.Phase.SELECT;scheduler.clear();comparison=null;clearTiming();
    }
    void begin(int index){
        if(campaign==null||!campaign.open(index))return;
        campaign.selected=index;level=campaign.level(index);inspector=false;
        resetRun();
    }
    void primary(){
        if(model.phase==GameModel.Phase.PAUSED){togglePause();return;}
        if(model.phase==GameModel.Phase.RUNNING)return;
        if(campaign!=null){
            if(model.phase==GameModel.Phase.MENU){list();return;}
            if(model.phase==GameModel.Phase.SELECT){begin(campaign.selected);return;}
            if(model.phase==GameModel.Phase.WON){
                int next=model.level.stage.ordinal()+1;
                if(next<Campaign.COUNT)begin(next);else list();
                return;
            }
        }
        startOrRestart();
    }
    void choose(int slot){
        if(model.phase==GameModel.Phase.SELECT){
            if(slot>=0&&slot<Campaign.COUNT)campaign.selected=slot;
        }else if(model.phase!=GameModel.Phase.MENU&&slot<model.enemies.size()){
            inspector=true;pinned=slot;
        }
    }
    public void startOrRestart(){
        if(campaign!=null&&(model.phase==GameModel.Phase.SELECT||model.phase==GameModel.Phase.MENU))return;
        resetRun();
    }
    private void resetRun(){
        var algorithm=model.algorithm;
        model=new GameModel(level,++runSequence);model.algorithm=algorithm;model.start();
        scheduler=new GamePathScheduler();comparison=null;pinned=-1;clearTiming();droppedSimulationMs=0;pulses=0;sampleCount=sampleIndex=0;frameP95Ms=0;
    }
    public void menu(){model.phase=GameModel.Phase.MENU;scheduler.clear();clearTiming();}
    public void togglePause(){
        if(model.phase==GameModel.Phase.RUNNING)model.pause();else if(model.phase==GameModel.Phase.PAUSED)model.resume();
        clearTiming();
    }
    public void focusLost(){model.pause();clearTiming();}
    public void changeAlgorithm(Pathfinder.Algorithm a){
        if(model.algorithm==a)return;
        model.changeAlgorithm(a);scheduler.clear();comparison=null;pinned=-1;
    }
    private void clearTiming(){held.clear();bufferedDirection=-1;interactRequested=false;lastNanos=-1;timeRemainderNanos=0;accumulatorMs=0;}
    public void interact(){if(model.phase==GameModel.Phase.RUNNING)interactRequested=true;}
    public double renderAdvanceMs(){return model.phase==GameModel.Phase.RUNNING?accumulatorMs:0;}
    public void press(int key,int direction){
        if(model.phase==GameModel.Phase.SELECT){
            if(!held.containsKey(key))campaign.selected=Math.floorMod(campaign.selected+(direction<2?1:-1),Campaign.COUNT);
            held.put(key,direction);return;
        }
        if(model.phase!=GameModel.Phase.RUNNING)return;
        held.remove(key);held.put(key,direction);bufferedDirection=direction;
    }
    public void release(int key){held.remove(key);}
    int direction(){int direction=-1;for(int v:held.values())direction=v;return direction;}
    public void pulse(long nowNanos){
        long started=System.nanoTime();
        if(lastNanos<0){lastNanos=nowNanos;return;}
        long elapsed=Math.max(0,nowNanos-lastNanos);lastNanos=nowNanos;
        if(model.phase!=GameModel.Phase.RUNNING)return;
        long elapsedWithRemainder=elapsed+timeRemainderNanos;
        long millis=elapsedWithRemainder/1_000_000;timeRemainderNanos=elapsedWithRemainder%1_000_000;
        model.elapseActiveTime(millis);accumulatorMs+=millis;
        int steps=0;
        while(accumulatorMs>=STEP_MS&&steps<8&&model.phase==GameModel.Phase.RUNNING){
            int input=direction();if(input<0)input=bufferedDirection;
            boolean atBoundary=!model.player.moving();
            if(atBoundary&&interactRequested){useRelay();interactRequested=false;}
            model.tick(STEP_MS,input);
            if(atBoundary)bufferedDirection=-1;
            accumulatorMs-=STEP_MS;steps++;
        }
        if(accumulatorMs>=STEP_MS){long dropped=accumulatorMs-accumulatorMs%STEP_MS;droppedSimulationMs+=dropped;accumulatorMs%=STEP_MS;}
        if(model.phase==GameModel.Phase.WON&&campaign!=null)campaign.finish(model);
        if(model.phase==GameModel.Phase.RUNNING){
            for(var q:model.requests())scheduler.enqueue(q);
            scheduler.advance(model,4);
            if(comparison!=null&&!comparison.valid(model))comparison=null;
            if(comparison!=null&&scheduler.pending()==0&&!comparison.done())comparison.advance(model);
        }
        lastPulseMs=(System.nanoTime()-started)/1e6;pulseSamples[sampleIndex++%pulseSamples.length]=lastPulseMs;
        sampleCount=Math.min(sampleCount+1,pulseSamples.length);pulses++;
        if(pulses%60==0){double[] sorted=Arrays.copyOf(pulseSamples,sampleCount);Arrays.sort(sorted);frameP95Ms=sorted[Math.max(0,(int)Math.ceil(.95*sampleCount)-1)];}
    }
}
