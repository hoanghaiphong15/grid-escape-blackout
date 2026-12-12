import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Resource-based loading works from any current directory, including inside a JAR. */
public final class LevelLoader {
    private static InputStream resource(String name)throws IOException {
        InputStream in=LevelLoader.class.getResourceAsStream(name);
        if(in==null)throw new IOException("Missing bundled level resource: "+name);return in;
    }
    public static LevelDefinition loadDefault()throws IOException {
        return load(Mission.BLACKOUT);
    }
    static LevelDefinition load(Mission stage)throws IOException {
        String base="/levels/"+stage.file;
        try(InputStream in=resource(base+".properties");
            BufferedReader reader=new BufferedReader(new InputStreamReader(resource(base+".txt"),StandardCharsets.UTF_8))) {
            Properties p=new Properties();p.load(new InputStreamReader(in,StandardCharsets.UTF_8));
            if(!"1".equals(p.getProperty("schemaVersion")))throw new IOException("Unsupported level schema");
            List<String> lines=reader.lines().toList();
            if(lines.isEmpty())throw new IOException("Empty level map");
            Grid g=new Grid(lines.get(0).length(),lines.size());
            for(int y=0;y<g.height;y++){
                if(lines.get(y).length()!=g.width)throw new IOException("Ragged level map at row "+y);
                for(int x=0;x<g.width;x++){
                    char c=lines.get(y).charAt(x);
                    if(c!='.'&&c!='#'&&(c<'1'||c>'9'))throw new IOException("Invalid tile at "+x+","+y);
                    g.set(g.id(x,y),c=='#'?0:c=='.'?1:c-'0');
                }
            }
            int[] npcs=cells(g,p.getProperty("npcSpawns"));
            int terminalCount=Integer.parseInt(p.getProperty("terminalCount","0"));
            LevelDefinition.Terminal[] terminals=new LevelDefinition.Terminal[terminalCount];
            for(int i=0;i<terminalCount;i++)terminals[i]=new LevelDefinition.Terminal(p.getProperty("terminal."+i+".name","RELAY "+(i+1)),
                cell(g,p.getProperty("terminal."+i+".cell")),cells(g,p.getProperty("terminal."+i+".gates")));
            int[][] patrols=new int[npcs.length][];
            for(int i=0;i<npcs.length;i++)patrols[i]=p.containsKey("patrol."+i)?cells(g,p.getProperty("patrol."+i)):new int[]{npcs[i]};
            List<int[]> beams=new ArrayList<>();
            for(String line:p.getProperty("beams","").split("[|]"))if(!line.isBlank())beams.add(cells(g,line));
            return new LevelDefinition(p.getProperty("name","Blackout"),g,cell(g,p.getProperty("spawn")),
                cell(g,p.getProperty("exit")),cells(g,p.getProperty("cores")),cells(g,p.getProperty("npcSpawns")),
                cells(g,p.getProperty("gates")),Long.parseLong(p.getProperty("timeLimitMs","180000")),terminals,patrols,cells(g,p.getProperty("initiallyClosed")),
                stage,cells(g,p.getProperty("shadows")),cells(g,p.getProperty("cameras")),beams.toArray(int[][]::new));
        }catch(IllegalArgumentException e){throw new IOException("Invalid level: "+e.getMessage(),e);}
    }
    private static int cell(Grid g,String text){
        if(text==null)throw new IllegalArgumentException("Missing coordinates");
        String[] xy=text.strip().split(",");if(xy.length!=2)throw new IllegalArgumentException("Expected x,y");
        return g.id(Integer.parseInt(xy[0]),Integer.parseInt(xy[1]));
    }
    private static int[] cells(Grid g,String text){
        if(text==null||text.isBlank())return new int[0];
        return Arrays.stream(text.split(";")).mapToInt(s->cell(g,s)).toArray();
    }
}
