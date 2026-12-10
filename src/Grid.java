import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Four-way graph. Entering cell v costs weight[v]; the source is free. */
public final class Grid {
    public final int width, height;
    private final byte[] weights; // 0 = blocked, 1..9 = positive entry cost
    private long version;
    public Grid(int width, int height) {
        if (width < 1 || height < 1 || width > 500 || height > 500)
            throw new IllegalArgumentException("Grid dimensions must be 1..500");
        this.width = width; this.height = height;
        weights = new byte[width * height]; Arrays.fill(weights, (byte)1);
    }
    public int size() { return weights.length; }
    public long version() { return version; }
    public int id(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) throw new IllegalArgumentException("Cell outside grid");
        return y * width + x;
    }
    public int x(int id) { check(id); return id % width; }
    public int y(int id) { check(id); return id / width; }
    private void check(int id) { if (id < 0 || id >= size()) throw new IllegalArgumentException("Invalid cell"); }
    public int weight(int id) { check(id); return weights[id]; }
    public boolean walkable(int id) { return weight(id) > 0; }
    public void set(int id, int cost) {
        check(id);
        if (cost < 0 || cost > 9) throw new IllegalArgumentException("Cost must be 0..9");
        if (weights[id] != cost) { weights[id] = (byte)cost; version++; }
    }
    public void block(int id) { set(id, 0); }
    public void unblock(int id) { set(id, 1); }
    public Grid copy() {
        Grid g = new Grid(width, height); System.arraycopy(weights, 0, g.weights, 0, size()); g.version = version; return g;
    }
    /** Deterministic neighbor order: east, south, west, north. */
    public int neighbor(int id, int direction) {
        return switch (direction) {
            case 0 -> id % width + 1 < width ? id + 1 : -1;
            case 1 -> id + width < size() ? id + width : -1;
            case 2 -> id % width > 0 ? id - 1 : -1;
            case 3 -> id >= width ? id - width : -1;
            default -> throw new IllegalArgumentException("Direction must be 0..3");
        };
    }
    public static Grid random(int w, int h, long seed, double density, boolean weighted) {
        if (density < 0 || density >= 1) throw new IllegalArgumentException("Density must be in [0,1)");
        Grid g = new Grid(w,h); Random r = new Random(seed);
        for (int i=0; i<g.size(); i++) g.set(i, r.nextDouble()<density ? 0 : weighted && r.nextDouble()<0.2 ? 4 : 1);
        g.unblock(0); g.unblock(g.size()-1); return g;
    }
    public static Grid load(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || lines.get(0).isEmpty()) throw new IOException("Empty map");
        int w = lines.get(0).strip().length(); Grid g;
        try { g = new Grid(w, lines.size()); } catch (IllegalArgumentException e) { throw new IOException(e.getMessage()); }
        for (int y=0; y<lines.size(); y++) {
            String line = lines.get(y).strip();
            if (line.length()!=w) throw new IOException("Map rows must have equal lengths");
            for(int x=0;x<w;x++) {
                char c=line.charAt(x);
                if(c!='#' && c!='.' && (c<'1'||c>'9')) throw new IOException("Allowed map characters: # . 1..9");
                g.set(g.id(x,y),c=='#'?0:c=='.'?1:c-'0');
            }
        } return g;
    }
    public void save(Path path) throws IOException {
        StringBuilder b=new StringBuilder();
        for(int y=0;y<height;y++) { for(int x=0;x<width;x++) {int c=weight(id(x,y)); b.append(c==0?'#':c==1?'.':(char)('0'+c));} b.append('\n'); }
        Files.writeString(path,b,StandardCharsets.UTF_8);
    }
}
