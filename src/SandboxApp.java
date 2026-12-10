import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/** Offline Java Swing demonstration; all metrics are produced by Pathfinder/BatchScheduler. */
public final class SandboxApp extends JPanel {
    private Grid grid;
    private int start,goal,shown,npc,pathPosition,generation;
    private Pathfinder.Result result;
    private final JComboBox<String> algorithm=new JComboBox<>(new String[]{"A* (Manhattan)","Dijkstra"});
    private final JComboBox<String> tool=new JComboBox<>(new String[]{"Toggle wall","Road (cost 1)","Swamp (cost 4)","Set start","Set goal"});
    private final JSpinner size=new JSpinner(new SpinnerNumberModel(30,5,500,5));
    private final JSpinner agents=new JSpinner(new SpinnerNumberModel(20,20,100,10));
    private final JSpinner budget=new JSpinner(new SpinnerNumberModel(4.0,0.05,100.0,0.5));
    private final JLabel summary=new JLabel(" "),frameStatus=new JLabel(" ");
    private final JTextArea detail=new JTextArea();
    private final DefaultTableModel rows=new DefaultTableModel(new String[]{"NPC","Start","Goal","Cost","Expanded"},0) {
        public boolean isCellEditable(int r,int c){return false;}
    };
    private final Canvas canvas=new Canvas();
    private final javax.swing.Timer timer;
    private boolean playing;
    private SwingWorker<Pathfinder.Result,Void> worker;
    private BatchScheduler batch;
    private List<BatchScheduler.Query> batchQueries=List.of();
    private int[] batchPositions=new int[0];
    private List<int[]> batchPaths=List.of();
    private int tick,goalRound;
    private final JButton play=new JButton("Play / pause NPC");
    public SandboxApp() {
        setLayout(new BorderLayout(12,12));setBorder(new EmptyBorder(16,16,16,16));setBackground(new Color(242,245,249));
        JLabel title=new JLabel("NPC PATHFINDING SANDBOX");title.setFont(new Font("SansSerif",Font.BOLD,23));
        JLabel subtitle=new JLabel("A09  |  Weighted terrain  |  Dynamic obstacles  |  A* vs Dijkstra");
        JPanel heading=new JPanel(new GridLayout(2,1));heading.setOpaque(false);heading.add(title);heading.add(subtitle);add(heading,BorderLayout.NORTH);
        JPanel control=new JPanel();control.setLayout(new BoxLayout(control,BoxLayout.Y_AXIS));control.setPreferredSize(new Dimension(246,600));
        control.setBorder(new EmptyBorder(10,10,10,10));
        section(control,"SINGLE ROUTE");field(control,"Algorithm",algorithm);field(control,"Map size (N x N)",size);
        button(control,"Generate seeded map",()->newMap((Integer)size.getValue()));
        button(control,"Open ASCII map...",()->openMap());button(control,"Save ASCII map...",()->saveMap());
        field(control,"Click map to edit",tool);button(control,"Run / replan",()->replan());
        button(control,"Step expansion",()->{shown=Math.min(shown+1,result==null?0:result.expansionOrder().length);canvas.repaint();updateDetail();});
        play.addActionListener(e->{playing=!playing;play.setText(playing?"Pause NPC":"Play / pause NPC");});control.add(play);
        button(control,"Compare optimal costs",()->compare());
        control.add(Box.createVerticalStrut(16));section(control,"BATCH ROUTING");field(control,"NPCs (20-100)",agents);field(control,"Budget per frame (ms)",budget);
        button(control,"New goals + run batch",()->startBatch(false));
        button(control,"Cancel batch",()->{batch=null;batchPaths=List.of();frameStatus.setText("Batch cancelled");});
        JLabel legend=new JLabel("<html><br>White: road (1)<br>Amber: swamp (4)<br>Navy: wall<br>Cyan: discovered frontier<br>Blue: expanded cells<br>Green: route / start<br>Red: goal<br>Purple: NPC position</html>");control.add(legend);
        control.add(Box.createVerticalGlue());
        add(control,BorderLayout.WEST);
        JPanel middle=new JPanel(new BorderLayout(4,8));middle.setOpaque(false);middle.add(canvas,BorderLayout.CENTER);
        JPanel status=new JPanel(new GridLayout(2,1));status.add(summary);status.add(frameStatus);middle.add(status,BorderLayout.SOUTH);add(middle,BorderLayout.CENTER);
        JPanel evidence=new JPanel(new BorderLayout(4,8));evidence.setPreferredSize(new Dimension(280,600));
        detail.setEditable(false);detail.setFont(new Font("Monospaced",Font.PLAIN,12));detail.setLineWrap(true);detail.setWrapStyleWord(true);detail.setMargin(new Insets(8,8,8,8));
        evidence.add(new JScrollPane(detail),BorderLayout.CENTER);
        JTable table=new JTable(rows);JScrollPane scroll=new JScrollPane(table);scroll.setPreferredSize(new Dimension(280,250));evidence.add(scroll,BorderLayout.SOUTH);add(evidence,BorderLayout.EAST);
        timer=new javax.swing.Timer(30,e->onTick());
        newMap(30);algorithm.addActionListener(e->{
            if(batch!=null||!batchPaths.isEmpty()){
                batch=null;batchPaths=List.of();batchPositions=new int[0];rows.setRowCount(0);
                frameStatus.setText("Algorithm changed - start a new batch");
            }
            replan();
        });timer.start();
    }
    private void section(JPanel p,String text){JLabel l=new JLabel(text);l.setFont(l.getFont().deriveFont(Font.BOLD));p.add(l);p.add(Box.createVerticalStrut(6));}
    private void field(JPanel p,String text,JComponent c){p.add(new JLabel(text));c.setMaximumSize(new Dimension(230,28));p.add(c);p.add(Box.createVerticalStrut(7));}
    private void button(JPanel p,String text,Runnable r){JButton b=new JButton(text);b.addActionListener(e->r.run());b.setAlignmentX(LEFT_ALIGNMENT);p.add(b);p.add(Box.createVerticalStrut(5));}
    private Pathfinder.Algorithm selected(){return algorithm.getSelectedIndex()==0?Pathfinder.Algorithm.ASTAR:Pathfinder.Algorithm.DIJKSTRA;}
    private void newMap(int n){
        grid=Grid.random(n,n,20261209,0.17,true);
        // A guaranteed initial demonstration route along the top and right edges.
        for(int x=0;x<n;x++)grid.set(grid.id(x,0),1);for(int y=0;y<n;y++)grid.set(grid.id(n-1,y),1);
        start=npc=0;goal=grid.size()-1;batch=null;batchQueries=List.of();batchPaths=List.of();batchPositions=new int[0];rows.setRowCount(0);replan();
    }
    private void error(Exception e){JOptionPane.showMessageDialog(this,e.getMessage(),"Input error",JOptionPane.ERROR_MESSAGE);}
    private void openMap(){JFileChooser c=new JFileChooser(new File("data"));if(c.showOpenDialog(this)==JFileChooser.APPROVE_OPTION)try{
        Grid loaded=Grid.load(c.getSelectedFile().toPath());grid=loaded;start=npc=0;goal=grid.size()-1;
        batch=null;batchQueries=List.of();batchPaths=List.of();batchPositions=new int[0];rows.setRowCount(0);replan();
    }catch(Exception e){error(e);}}
    private void saveMap(){JFileChooser c=new JFileChooser(new File("data"));if(c.showSaveDialog(this)==JFileChooser.APPROVE_OPTION)try{
        Path p=c.getSelectedFile().toPath();if(Files.exists(p)&&JOptionPane.showConfirmDialog(this,"Replace existing map?","Save",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;grid.save(p);
    }catch(Exception e){error(e);}}
    private void replan(){
        if(worker!=null)worker.cancel(true);final int request=++generation;
        Grid snapshot=grid.copy();int source=npc,target=goal;Pathfinder.Algorithm a=selected();
        result=null;shown=pathPosition=0;summary.setText("Computing route from " + coord(source)+"...");canvas.repaint();
        worker=new SwingWorker<>(){
            protected Pathfinder.Result doInBackground(){
                Pathfinder.Search s=new Pathfinder.Search(snapshot,source,target,a,true);
                while(!s.done()&&!isCancelled())s.step(512,Long.MAX_VALUE);
                return isCancelled()?null:s.result();
            }
            protected void done(){
                if(request!=generation||isCancelled())return;
                try{result=get();summary.setText(result.found()?String.format("Cost %d  |  %d expanded  |  %.3f ms compute",result.cost(),result.expanded(),result.computeNanos()/1e6):"NO PATH - goal cannot be reached");updateDetail();canvas.repaint();}
                catch(Exception e){error(e);}
            }
        };worker.execute();
    }
    private String coord(int id){return "("+grid.x(id)+","+grid.y(id)+")";}
    private void updateDetail(){
        if(result==null){detail.setText("Route is being computed.");return;}
        detail.setText("SEARCH EVIDENCE\n\nAlgorithm: "+selected()+"\nGraph: "+grid.width+" x "+grid.height+"\nMap revision: "+grid.version()+
            "\nCost model: enter destination\nMoves: E, S, W, N\nHeuristic: Manhattan x 1\n\nState: "+(result.found()?"PATH FOUND":"NO PATH")+
            "\nCost: "+result.cost()+"\nSteps: "+Math.max(0,result.path().length-1)+"\nExpanded: "+result.expanded()+"\nRelaxations tested: "+result.relaxed()+
            "\nHeap pushes: "+result.pushes()+"\nPeak heap entries: "+result.peakOpen()+String.format("\nCompute: %.3f ms",result.computeNanos()/1e6)+
            "\n\nReplay: "+shown+" / "+result.expansionOrder().length+" expansions\n\nUse Step to inspect search. Play reveals expansions then moves the purple NPC along the green route.\n\nEditing the grid discards old searches and replans from the current NPC position. Batch agents plan independently; collisions are not prevented.");
    }
    private void compare(){
        Grid snapshot=grid.copy();int s=npc,t=goal,rev= generation;
        summary.setText("Comparing A* and Dijkstra...");
        new SwingWorker<String,Void>(){
            protected String doInBackground(){var a=Pathfinder.route(snapshot,s,t,Pathfinder.Algorithm.ASTAR,false);var d=Pathfinder.route(snapshot,s,t,Pathfinder.Algorithm.DIJKSTRA,false);
                return "Reference agreement: "+(a.cost()==d.cost()&&a.found()==d.found()?"PASS":"FAIL")+"\n\nA* cost: "+a.cost()+"\nDijkstra cost: "+d.cost()+"\nA* expanded: "+a.expanded()+"\nDijkstra expanded: "+d.expanded()+String.format("\nA* %.3f ms\nDijkstra %.3f ms\n\nSingle runs include JVM noise. Use benchmark.csv for repeated measurements.",a.computeNanos()/1e6,d.computeNanos()/1e6);}
            protected void done(){if(rev!=generation)return;try{detail.setText(get());summary.setText("Comparison completed - see evidence panel");}catch(Exception e){error(e);}}
        }.execute();
    }
    private void startBatch(boolean reusePositions){
        int count=(Integer)agents.getValue();Random r=new Random(731L+goalRound++);List<Integer> cells=new ArrayList<>();
        for(int i=0;i<grid.size();i++)if(grid.walkable(i))cells.add(i);
        if(cells.isEmpty()){frameStatus.setText("NO PATH: map has no walkable cells");return;}
        List<BatchScheduler.Query> q=new ArrayList<>();
        for(int i=0;i<count;i++)q.add(new BatchScheduler.Query(reusePositions&&i<batchPositions.length&&grid.walkable(batchPositions[i])?batchPositions[i]:cells.get(r.nextInt(cells.size())),cells.get(r.nextInt(cells.size()))));
        batchQueries=q;batchPositions=new int[count];for(int i=0;i<count;i++)batchPositions[i]=q.get(i).start();
        batchPaths=List.of();batch=new BatchScheduler(grid,q,selected());rows.setRowCount(0);frameStatus.setText("Batch queued: "+count+" routes");canvas.repaint();
    }
    private void onTick(){
        tick++;
        if(batch!=null&&!batch.done()) {
            var f=batch.advanceFrame(((Number)budget.getValue()).doubleValue());
            frameStatus.setText(String.format("Frame %d: %d completed, %d pending | %.3f ms | overruns %d%s",f.number(),f.completed(),f.pending(),f.elapsedNanos()/1e6,batch.overruns(),f.overBudget()?" (OVER BUDGET)":""));
            if(batch.done()) {
                List<int[]> paths=new ArrayList<>();
                for(int i=0;i<batch.results.size();i++){var res=batch.results.get(i);var q=batchQueries.get(i);paths.add(res.path());rows.addRow(new Object[]{i+1,coord(q.start()),coord(q.goal()),res.found()?res.cost():"NO PATH",res.expanded()});}
                batchPaths=paths;
            }
        }
        if(playing&&result!=null){
            if(shown<result.expansionOrder().length){shown=Math.min(shown+Math.max(1,result.expanded()/100),result.expanded());updateDetail();}
            else if(tick%5==0&&result.found()&&pathPosition+1<result.path().length){npc=result.path()[++pathPosition];}
        }
        if(playing&&tick%5==0&&!batchPaths.isEmpty()){
            boolean moved=false;
            for(int i=0;i<batchPaths.size();i++){int[] path=batchPaths.get(i);for(int j=0;j+1<path.length;j++)if(path[j]==batchPositions[i]){batchPositions[i]=path[j+1];moved=true;break;}}
            if(!moved&&batch!=null&&batch.done()){batch=null;frameStatus.setText("NPCs finished. Use New goals + run batch for changing targets.");}
        }
        canvas.repaint();
    }
    private final class Canvas extends JPanel {
        private double cell; private int ox,oy;
        Canvas(){setPreferredSize(new Dimension(640,640));setBackground(Color.WHITE);addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){edit(e);}});}
        private void edit(MouseEvent e){
            int x=(int)Math.floor((e.getX()-ox)/cell),y=(int)Math.floor((e.getY()-oy)/cell);
            if(x<0||y<0||x>=grid.width||y>=grid.height)return;int id=grid.id(x,y);
            switch(tool.getSelectedIndex()){
                case 0 -> {if(id==npc||id==goal)return;for(int pos:batchPositions)if(id==pos)return;grid.set(id,grid.walkable(id)?0:1);}
                case 1 -> grid.set(id,1);case 2 -> grid.set(id,4);
                case 3 -> {grid.unblock(id);start=npc=id;}
                case 4 -> {grid.unblock(id);goal=id;}
            }
            boolean rerun=batch!=null||!batchPaths.isEmpty();replan();if(rerun)startBatch(true);
        }
        protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
            cell=Math.min((getWidth()-12.0)/grid.width,(getHeight()-12.0)/grid.height);ox=(int)((getWidth()-cell*grid.width)/2);oy=(int)((getHeight()-cell*grid.height)/2);
            boolean[] expanded=new boolean[grid.size()];if(result!=null)for(int i=0;i<shown;i++)expanded[result.expansionOrder()[i]]=true;
            for(int v=0;v<grid.size();v++){
                int cost=grid.weight(v);Color c=cost==0?new Color(30,42,62):cost==1?new Color(248,250,252):new Color(245,200,104);
                if(result!=null&&cost>0){if(expanded[v])c=new Color(146,193,230);else if(result.discoveredAt()[v]>=0&&result.discoveredAt()[v]<=shown)c=new Color(185,234,237);}
                tile(g,v,c);if(cell>15&&cost>1){g.setColor(new Color(100,70,20));g.drawString(""+cost,ox+(int)(v%grid.width*cell)+3,oy+(int)((v/grid.width+0.7)*cell));}
            }
            if(result!=null&&shown==result.expanded())for(int v:result.path())tile(g,v,new Color(106,206,150));
            marker(g,start,new Color(17,139,80),"S");marker(g,goal,new Color(222,69,73),"G");marker(g,npc,new Color(126,65,184),"N");
            for(int i=0;i<batchPositions.length;i++)marker(g,batchPositions[i],new Color(145,65,180),""+(i+1));
            g.dispose();
        }
        private void tile(Graphics2D g,int v,Color c){int x=ox+(int)(v%grid.width*cell),y=oy+(int)(v/grid.width*cell);g.setColor(c);g.fillRect(x,y,(int)Math.ceil(cell),(int)Math.ceil(cell));if(cell>=7){g.setColor(new Color(219,225,232));g.drawRect(x,y,(int)cell,(int)cell);}}
        private void marker(Graphics2D g,int v,Color c,String text){int x=ox+(int)(v%grid.width*cell),y=oy+(int)(v/grid.width*cell);g.setColor(c);g.fillOval(x+1,y+1,Math.max(2,(int)cell-2),Math.max(2,(int)cell-2));if(cell>=15){g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,Math.max(9,(int)cell/2)));g.drawString(text,x+3,y+(int)(cell*.73));}}
    }
    /** Deterministic headless render of the real Swing component, for report/QC only. */
    private void screenshot(Path path)throws Exception {
        timer.stop();generation++;if(worker!=null)worker.cancel(true);
        result=Pathfinder.route(grid,start,goal,selected(),true);shown=result.expanded();updateDetail();
        summary.setText(String.format("Cost %d | %d expanded | %.3f ms compute",result.cost(),result.expanded(),result.computeNanos()/1e6));
        setSize(1330,850);layoutTree(this);BufferedImage image=new BufferedImage(getWidth(),getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();printAll(g);g.dispose();ImageIO.write(image,"png",path.toFile());
    }
    private static void layoutTree(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container)layoutTree((Container)child);}
    private static void awaitRoute(SandboxApp app)throws Exception{
        for(int i=0;i<500;i++){final boolean[] ready={false};SwingUtilities.invokeAndWait(()->ready[0]=app.result!=null);if(ready[0])return;Thread.sleep(10);}
        throw new AssertionError("GUI route worker did not finish");
    }
    private static void smokeTest()throws Exception{
        final SandboxApp[] holder={null};
        SwingUtilities.invokeAndWait(()->{holder[0]=new SandboxApp();holder[0].timer.stop();});SandboxApp app=holder[0];awaitRoute(app);
        SwingUtilities.invokeAndWait(()->{
            app.grid=new Grid(5,2);app.start=app.npc=0;app.goal=4;app.replan();
            app.setSize(1330,850);layoutTree(app);
        });awaitRoute(app);
        SwingUtilities.invokeAndWait(()->{
            if(app.result.cost()!=4)throw new AssertionError("GUI initial cost");
            app.shown=1;app.play.doClick();app.onTick();app.play.doClick();
            if(app.shown<2||app.playing)throw new AssertionError("Play/pause or replay failed");
            BufferedImage b=new BufferedImage(1330,850,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();app.printAll(g);g.dispose();
            int x=app.canvas.ox+(int)(2.5*app.canvas.cell),y=app.canvas.oy+(int)(.5*app.canvas.cell);
            app.canvas.dispatchEvent(new MouseEvent(app.canvas,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,x,y,1,false));
        });awaitRoute(app);
        SwingUtilities.invokeAndWait(()->{
            if(app.grid.walkable(2)||app.result.cost()!=6)throw new AssertionError("Map click did not replan the catalog detour");
            app.algorithm.setSelectedIndex(1);
        });awaitRoute(app);
        SwingUtilities.invokeAndWait(()->{
            if(app.result.cost()!=6)throw new AssertionError("Algorithm selector lost optimality");
            app.agents.setValue(100);app.startBatch(false);int count=0;
            while(!app.batch.done()){app.onTick();if(++count>10000)throw new AssertionError("GUI batch stalled");}
            if(app.rows.getRowCount()!=100)throw new AssertionError("GUI table did not show all agents");
            app.newMap(10);
            if(app.batchPositions.length!=0||app.rows.getRowCount()!=0)throw new AssertionError("New map retained stale agents");
        });awaitRoute(app);
        System.out.println("GUI SMOKE PASS: route worker, play/pause, real canvas mouse event, dynamic detour 4->6, algorithm selector, 100-agent table, reset.");
        System.out.println("This is a headless Swing integration test; native desktop mouse/window behavior has not been verified.");
    }
    public void disposeSession(){timer.stop();generation++;if(worker!=null)worker.cancel(true);batch=null;playing=false;}
    public static void main(String[] args)throws Exception{
        if(args.length==1&&args[0].equals("--gui-test")){smokeTest();System.exit(0);}
        if(args.length==2&&args[0].equals("--screenshot")) {SwingUtilities.invokeAndWait(()->{try{new SandboxApp().screenshot(Path.of(args[1]));}catch(Exception e){throw new RuntimeException(e);}});System.exit(0);}
        SwingUtilities.invokeLater(()->{JFrame frame=new JFrame("A09 - Reactive NPC Pathfinding Sandbox");frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setContentPane(new SandboxApp());frame.setSize(1380,910);frame.setMinimumSize(new Dimension(1100,750));frame.setLocationRelativeTo(null);frame.setVisible(true);});
    }
}
