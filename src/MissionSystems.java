import java.util.*;

/** Per-run mission mechanics. The renderer reads these same fields and predicates. */
final class MissionSystems {
    final GameModel game;
    final Mission stage;
    int lure=-1,radioCell=-1,alarms,lures;
    long lureReady,radioUntil,exposure,cameraReady,nextFootstep,disabledUntil;
    boolean offline(){return game.simulationMs<disabledUntil;}
    private boolean touchingBeam;
    MissionSystems(GameModel game){this.game=game;stage=game.level.stage;}

    boolean hidden(int eye,int target){
        Grid grid=game.grid;
        return game.level.shadows.get(target)&&
          Math.abs(grid.x(eye)-grid.x(target))+Math.abs(grid.y(eye)-grid.y(target))>1;
    }
    boolean sees(int eye,int direction,int cell){
        return !hidden(eye,cell)&&PerceptionSystem.sees(game.grid,eye,direction,cell);
    }
    int facing(int i){return (int)((game.simulationMs/(stage==Mission.FINAL?1200:1600)+i+1)%4);}
    boolean watched(int v){
        if(offline()||game.simulationMs<cameraReady)return false;
        for(int i=0;i<game.level.cameras.length;i++)
            if(sees(game.level.cameras[i],facing(i),v))return true;
        return false;
    }
    // 0 green / 1 warning / 2 active. Each strip has its own phase.
    int beam(int i){
        if(offline())return 0;
        int period=stage==Mission.FINAL?2600:3400;
        long t=(game.simulationMs+i*930L)%period;
        return t<period/2-450?0:t<period/2?1:2;
    }
    boolean live(int v){
        for(int i=0;i<game.level.beams.length;i++)if(beam(i)==2)
            for(int cell:game.level.beams[i])if(cell==v)return true;
        return false;
    }
    void sensors(long millis){
        if(!stage.security()||game.protectedNow())return;
        int player=game.player.cell;
        boolean laser=live(player);
        if(laser&&!touchingBeam){
            alert(player,"Laser tripped. Patrols alerted. -5 seconds");
            game.elapsePenalty(5000);
        }
        touchingBeam=laser;
        if(!watched(player)){exposure=0;return;}
        exposure+=millis;
        if(exposure>=400){
            alert(player,"Camera lock. Leave the marked cell!");
            cameraReady=game.simulationMs+3000;exposure=0;
        }
    }
    private void alert(int cell,String message){
        alarms++;game.detections++;game.emit(GameModel.Event.DETECTED,cell);game.notice(message);
        report(cell,-1);
    }
    void report(int cell,int sender){
        if(!stage.security())return;
        // Only a confirmed position is broadcast. A second patrol covers an adjacent approach.
        radioCell=cell;radioUntil=game.simulationMs+2800;
        int assigned=0;
        for(var e:game.enemies)if(e.id!=sender&&canDistract(e)){
            int destination=cell;
            if(assigned>0){
                for(int d=0;d<4;d++){
                    int v=game.grid.neighbor(cell,(e.id+d)%4);
                    if(v>=0&&game.grid.walkable(v)){destination=v;break;}
                }
            }
            investigate(e,destination,3600,true);
            if(++assigned==2)break;
        }
    }
    void reset(){exposure=0;touchingBeam=false;radioCell=-1;lure=-1;radioUntil=0;}
    boolean canDistract(GameModel.Actor e){
        return e.brain==GameModel.Brain.PATROL||e.brain==GameModel.Brain.RETURN||e.brain==GameModel.Brain.INVESTIGATE;
    }
    private void investigate(GameModel.Actor e,int cell,long duration,boolean signal){
        e.noise=cell;e.heardDoor=!signal;e.radio=signal;e.listenUntil=game.simulationMs+duration;
        e.clearPath();e.brain=GameModel.Brain.INVESTIGATE;e.desiredGoal=cell;
    }
    void throwLure(){
        if(stage!=Mission.WAREHOUSE||game.phase!=GameModel.Phase.RUNNING)return;
        if(game.simulationMs<lureReady){game.notice("Lure recharging.");return;}
        int target=game.player.cell;
        for(int i=0;i<5;i++){
            int next=game.grid.neighbor(target,game.player.facing);
            if(next<0||!game.grid.walkable(next))break;
            target=next;
        }
        if(target==game.player.cell){game.notice("Face an open aisle before throwing.");return;}
        lure=target;lures++;lureReady=game.simulationMs+5000;
        int n=noise(target,10,2);
        game.emit(GameModel.Event.LURE,target);
        game.notice(n==0?"Lure landed outside hearing range.":"Noise lure active. Move behind cover.");
    }
    void footstep(){
        if(stage!=Mission.WAREHOUSE||game.grid.weight(game.player.cell)==1||game.simulationMs<nextFootstep)return;
        nextFootstep=game.simulationMs+550;
        if(noise(game.player.cell,6,1)>0)game.notice("Noisy floor! A patrol heard your step.");
    }
    /** BFS over walkable edges, independent of movement weights. */
    int noise(int cell,int range,int max){
        Grid g=game.grid;
        BitSet seen=new BitSet();seen.set(cell);
        ArrayDeque<Integer> q=new ArrayDeque<>();q.add(cell);
        int count=0;
        for(int distance=0;distance<=range&&!q.isEmpty();distance++){
            for(int n=q.size();n>0;n--){
                int v=q.remove();
                for(var e:game.enemies)if(e.cell==v&&canDistract(e)){
                    investigate(e,cell,3800,false);
                    if(++count==max)return count;
                }
                for(int d=0;d<4;d++){
                    int u=g.neighbor(v,d);
                    if(u>=0&&g.walkable(u)&&!seen.get(u)){seen.set(u);q.add(u);}
                }
            }
        }
        return count;
    }
}
