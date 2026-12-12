/** Ordered campaign settings. Movement and awareness times use simulation milliseconds. */
enum Mission {
    TRAINING("training","Training Facility","WASD to move. Stand beside A and press E.",320,1000,0x77efa4),
    BLACKOUT("level01","Blackout","Swap gates to reroute patrols. Tab shows the detour.",220,600,0x61ffdf),
    WAREHOUSE("warehouse","Silent Warehouse","Hide in blue shade. SPACE throws a noise lure.",220,560,0xab9fff),
    SECURITY("security","Security Complex","Avoid camera sweeps. Cross lasers when green.",200,520,0xffb560),
    FINAL("final","Final Protocol","Get all three relays. Escape the final lockdown.",180,480,0xff687f);

    final String file,title,hint;
    final int guardStep,warning,tint;
    Mission(String file,String title,String hint,int step,int warning,int tint){
        this.file=file;this.title=title;this.hint=hint;guardStep=step;this.warning=warning;this.tint=tint;
    }
    boolean security(){return this==SECURITY||this==FINAL;}
    int number(){return ordinal()+1;}
}
