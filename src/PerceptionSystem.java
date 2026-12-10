/** Four-direction 90-degree cone, range six, occluded by solid terrain. No Swing. */
public final class PerceptionSystem {
    private PerceptionSystem(){}
    public static boolean sees(Grid g,int from,int facing,int target){
        if(!g.walkable(from)||!g.walkable(target))return false;
        int dx=g.x(target)-g.x(from),dy=g.y(target)-g.y(from);
        if(dx*dx+dy*dy>36)return false;
        if(dx==0&&dy==0)return true;
        int forward=switch(facing){case 0->dx;case 1->dy;case 2->-dx;default->-dy;};
        int sideways=(facing==0||facing==2)?Math.abs(dy):Math.abs(dx);
        return forward>0&&sideways<=forward&&lineOfSight(g,from,target);
    }
    /** Conservative supercover traversal. A diagonal ray cannot see through two touching walls. */
    public static boolean lineOfSight(Grid g,int from,int to){
        int x=g.x(from),y=g.y(from),tx=g.x(to),ty=g.y(to);
        int nx=Math.abs(tx-x),ny=Math.abs(ty-y),sx=Integer.compare(tx,x),sy=Integer.compare(ty,y),ix=0,iy=0;
        while(ix<nx||iy<ny){
            long decision=(1L+2L*ix)*ny-(1L+2L*iy)*nx;
            if(decision==0){
                if(!g.walkable(g.id(x+sx,y))||!g.walkable(g.id(x,y+sy)))return false;
                x+=sx;y+=sy;ix++;iy++;
            }else if(decision<0){x+=sx;ix++;}else{y+=sy;iy++;}
            if(!g.walkable(g.id(x,y)))return false;
        }return true;
    }
}
