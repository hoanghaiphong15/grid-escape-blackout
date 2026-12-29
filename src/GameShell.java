import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** One active game timer. Lab is an explicitly opened, owned window with cleanup. */
public final class GameShell extends JPanel {
    final GameController controller;
    final GamePanel board;
    final javax.swing.Timer timer;
    private JFrame labFrame;
    private final GameAudio audio=new GameAudio();
    private final java.util.Set<String> actionHeld=new java.util.HashSet<>();
    final JButton startButton=new JButton("New run"),pauseButton=new JButton("Pause / resume"),labButton=new JButton("Algorithm Lab"),traceButton=new JButton("AI trace");
    final JComboBox<String> algorithm=new JComboBox<>(new String[]{"A*","Dijkstra"});
    final JCheckBox motion=new JCheckBox("Less motion");
    final JButton soundButton=new JButton("Sound on");
    public GameShell(LevelDefinition level){this(new GameController(level));}
    GameShell(Campaign campaign){this(new GameController(campaign));}
    private GameShell(GameController c){
        controller=c;board=new GamePanel(controller);setLayout(new BorderLayout());setBackground(GamePanel.BG);
        JPanel toolbar=new JPanel(new FlowLayout(FlowLayout.LEFT,10,8));toolbar.setBackground(GamePanel.PANEL);
        toolbar.setBorder(BorderFactory.createEmptyBorder(0,14,0,10));
        for(JButton b:new JButton[]{startButton,pauseButton,labButton,traceButton}){
            b.setFocusPainted(false);b.setFocusable(false);b.setBackground(new Color(31,51,70));b.setForeground(GamePanel.TEXT);b.setFont(new Font("SansSerif",Font.PLAIN,12));toolbar.add(b);
        }
        JLabel label=new JLabel("NPC routing");label.setForeground(GamePanel.MUTED);label.setFont(new Font("SansSerif",Font.PLAIN,11));toolbar.add(label);
        algorithm.setFocusable(false);algorithm.setBackground(new Color(31,51,70));algorithm.setForeground(GamePanel.TEXT);toolbar.add(algorithm);
        motion.setFocusable(false);motion.setBackground(GamePanel.PANEL);motion.setForeground(GamePanel.MUTED);motion.setFont(new Font("SansSerif",Font.PLAIN,11));toolbar.add(motion);
        motion.addActionListener(e->controller.reducedMotion=motion.isSelected());
        soundButton.setFocusable(false);soundButton.setBackground(new Color(31,51,70));soundButton.setForeground(GamePanel.TEXT);soundButton.setFont(new Font("SansSerif",Font.PLAIN,11));toolbar.add(soundButton);
        soundButton.addActionListener(e->toggleSound());
        add(toolbar,BorderLayout.NORTH);add(board,BorderLayout.CENTER);toolbar.setVisible(false);
        board.lab=this::openLab;
        toolbar.setPreferredSize(new Dimension(0,44));
        addComponentListener(new ComponentAdapter(){
            public void componentResized(ComponentEvent e){
                toolbar.setPreferredSize(new Dimension(0,getWidth()<960?84:44));revalidate();
            }
        });
        startButton.addActionListener(e->{controller.startOrRestart();board.repaint();});
        pauseButton.addActionListener(e->{controller.togglePause();board.repaint();});
        traceButton.addActionListener(e->{controller.inspector=!controller.inspector;board.repaint();});
        labButton.addActionListener(e->openLab());
        algorithm.addActionListener(e->{controller.changeAlgorithm(algorithm.getSelectedIndex()==0?Pathfinder.Algorithm.ASTAR:Pathfinder.Algorithm.DIJKSTRA);board.repaint();});
        bindMovement("D",KeyEvent.VK_D,0);bindMovement("RIGHT",KeyEvent.VK_RIGHT,0);
        bindMovement("S",KeyEvent.VK_S,1);bindMovement("DOWN",KeyEvent.VK_DOWN,1);
        bindMovement("A",KeyEvent.VK_A,2);bindMovement("LEFT",KeyEvent.VK_LEFT,2);
        bindMovement("W",KeyEvent.VK_W,3);bindMovement("UP",KeyEvent.VK_UP,3);
        bindAction("P",()->controller.togglePause());bindAction("ESCAPE",()->{
            if(controller.model.phase==GameModel.Phase.SELECT)controller.menu();else controller.togglePause();
        });
        bindAction("L",controller::list);
        bindAction("F5",()->{
            if(controller.demo!=GameController.Demo.OFF||controller.model.phase==GameModel.Phase.MENU
                    ||controller.model.phase==GameModel.Phase.SELECT)controller.switchDemo(0);
        });
        bindAction("F6",()->{if(controller.demo!=GameController.Demo.OFF)controller.switchDemo(1);});
        bindAction("SPACE",()->controller.model.systems.throwLure());
        bindAction("R",()->controller.startOrRestart());bindAction("ENTER",()->board.activatePrimary());
        bindAction("E",()->controller.interact());bindAction("M",()->toggleSound());
        bindAction("TAB",()->{controller.inspector=!controller.inspector;});
        bindAction("F2",()->algorithm.setSelectedIndex(1-algorithm.getSelectedIndex()));
        bindAction("F3",this::openLab);
        bindAction("F4",()->motion.doClick(0));
        for(int i=0;i<=5;i++){
            int pin=i-1;
            bindAction(Integer.toString(i),()->controller.choose(pin));
        }
        setFocusTraversalKeysEnabled(false);board.setFocusTraversalKeysEnabled(false);
        timer=new javax.swing.Timer(16,e->{
            controller.pulse(System.nanoTime());audio.update(controller.model,controller.muted);
            boolean show=controller.model.phase==GameModel.Phase.PAUSED;
            if(toolbar.isVisible()!=show){toolbar.setVisible(show);revalidate();}
            if(controller.model.phase!=GameModel.Phase.MENU)board.repaint();
        });timer.setCoalesce(true);
    }
    private void bindAction(String key,Runnable action){
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key),key);
        getActionMap().put(key,new AbstractAction(){public void actionPerformed(ActionEvent e){if(actionHeld.add(key)){action.run();board.repaint();}}});
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released "+key),"up-"+key);
        getActionMap().put("up-"+key,new AbstractAction(){public void actionPerformed(ActionEvent e){actionHeld.remove(key);}});
    }
    private void bindMovement(String key,int code,int direction){
        String press="press-"+key,release="release-"+key;
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed "+key),press);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released "+key),release);
        getActionMap().put(press,new AbstractAction(){public void actionPerformed(ActionEvent e){controller.press(code,direction);}});
        getActionMap().put(release,new AbstractAction(){public void actionPerformed(ActionEvent e){controller.release(code);}});
    }
    void openLab(){
        focusLost();board.repaint();
        if(labFrame!=null){labFrame.toFront();return;}
        SandboxApp lab=new SandboxApp();labFrame=new JFrame("Grid Escape - Algorithm Lab");
        labFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);labFrame.setContentPane(lab);
        Rectangle bounds=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        labFrame.setSize(Math.min(1380,bounds.width),Math.min(910,bounds.height));
        labFrame.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));labFrame.addWindowListener(new WindowAdapter(){
            public void windowClosed(WindowEvent e){lab.disposeSession();labFrame=null;}
        });labFrame.setVisible(true);
    }
    void toggleSound(){controller.muted=!controller.muted;soundButton.setText(controller.muted?"Sound off":"Sound on");}
    public void focusLost(){actionHeld.clear();controller.focusLost();}
    public void activate(){board.requestFocusInWindow();audio.start();timer.start();}
    public void disposeSession(){timer.stop();audio.close();if(labFrame!=null)labFrame.dispose();}
}
