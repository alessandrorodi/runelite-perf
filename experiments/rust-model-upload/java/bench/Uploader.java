package bench;
import java.nio.IntBuffer; import net.runelite.api.*;
public interface Uploader {
 void temp(Model m,int o,int x,int y,int z,int cx,int cy,int cz,IntBuffer b);
 void sorted(Projection p,Model m,int o,int x,int y,int z,int cx,int cy,int cz,IntBuffer b,IntBuffer a,boolean pri);
}
