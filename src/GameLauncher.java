import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;

/** Playable game entry point; baseline sandbox remains available via --lab. */
public final class GameLauncher {
    static void layoutTree(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container)layoutTree((Container)child);}
    static void writeScreenshot(GameShell shell,Path output)throws Exception{
        shell.setSize(1280,850);layoutTree(shell);
        BufferedImage image=new BufferedImage(1280,850,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();
        shell.printAll(g);g.dispose();ImageIO.write(image,"png",output.toFile());
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].equals("--lab")){SandboxApp.main(new String[0]);return;}
        if(args.length==2&&(args[0].equals("--screenshot")||args[0].equals("--menu-screenshot")||args[0].equals("--select-screenshot"))){
            SwingUtilities.invokeAndWait(()->{try{
                GameShell shell=args[0].equals("--screenshot")?new GameShell(LevelLoader.loadDefault()):new GameShell(new Campaign(null));
                if(args[0].equals("--select-screenshot"))shell.controller.primary();
                if(args[0].equals("--screenshot")){
                    shell.controller.startOrRestart();shell.controller.inspector=true;
                    shell.controller.model.tick(100,-1);
                    shell.controller.model.simulationMs=2200;
                    for(var q:shell.controller.model.requests())shell.controller.scheduler.enqueue(q);
                    for(int i=0;i<100&&shell.controller.scheduler.pending()>0;i++)shell.controller.scheduler.advance(shell.controller.model,4);
                }
                writeScreenshot(shell,Path.of(args[1]));shell.disposeSession();
            }catch(Exception e){throw new RuntimeException(e);}});return;
        }
        SwingUtilities.invokeLater(()->{
            try{
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                GameShell shell=new GameShell(new Campaign(Path.of("save","campaign-v05.properties")));
                if(args.length==1&&args[0].equals("--demo"))shell.controller.switchDemo(0);
                JFrame frame=new JFrame("GRID ESCAPE: BLACKOUT - v0.5");
                Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);frame.setContentPane(shell);
                frame.setMinimumSize(new Dimension(Math.min(940,screen.width),Math.min(580,screen.height)));
                frame.setSize(Math.min(1280,screen.width),Math.min(838,screen.height));frame.setLocationRelativeTo(null);
                frame.addWindowFocusListener(new WindowAdapter(){public void windowLostFocus(WindowEvent e){shell.focusLost();shell.board.repaint();}});
                frame.addWindowListener(new WindowAdapter(){public void windowClosed(WindowEvent e){shell.disposeSession();}});
                frame.setVisible(true);shell.activate();
            }catch(Exception e){JOptionPane.showMessageDialog(null,e.getMessage(),"Grid Escape could not start",JOptionPane.ERROR_MESSAGE);e.printStackTrace();}
        });
    }
}
