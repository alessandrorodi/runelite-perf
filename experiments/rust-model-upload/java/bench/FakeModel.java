package bench;
import net.runelite.api.*;
/** Synthetic Model: every getter used by the uploader is a plain field read, others are stubs. */
public class FakeModel implements Model {
 int vc, fc, radius, diameter; float[] vx, vy, vz; int[] i1, i2, i3, c1, c2, c3, t1, t2, t3; byte[] trans, pri, bias, tf; short[] tex;
 byte mtrans, oa, oh = -1, os = -1, ol = -1;
 public int[] getFaceColors1() { return c1; }
 public int[] getFaceColors2() { return c2; }
 public int[] getFaceColors3() { return c3; }
 public short[] getUnlitFaceColors() { return null; }
 public int getSceneId() { return 0; }
 public void setSceneId(int a0) {  }
 public int getBufferOffset() { return 0; }
 public void setBufferOffset(int a0) {  }
 public int getUvBufferOffset() { return 0; }
 public void setUvBufferOffset(int a0) {  }
 public int getBottomY() { return 0; }
 public void calculateBoundsCylinder() {  }
 public byte getTransparency() { return mtrans; }
 public byte[] getFaceRenderPriorities() { return pri; }
 public byte[] getFaceBias() { return bias; }
 public int getRadius() { return radius; }
 public int getDiameter() { return diameter; }
 public void calculateExtreme(int a0) {  }
 public net.runelite.api.AABB getAABB(int a0) { return null; }
 public int getXYZMag() { return 0; }
 public boolean useBoundingBox() { return false; }
 public int[] getVertexNormalsX() { return null; }
 public int[] getVertexNormalsY() { return null; }
 public int[] getVertexNormalsZ() { return null; }
 public byte getOverrideAmount() { return oa; }
 public byte getOverrideHue() { return oh; }
 public byte getOverrideSaturation() { return os; }
 public byte getOverrideLuminance() { return ol; }
 public byte[] getTextureFaces() { return tf; }
 public int[] getTexIndices1() { return t1; }
 public int[] getTexIndices2() { return t2; }
 public int[] getTexIndices3() { return t3; }
 public net.runelite.api.Model getUnskewedModel() { return null; }
 public void drawFrustum(int a0, int a1, int a2, int a3, int a4, int a5, int a6) {  }
 public void drawOrtho(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7) {  }
 public int getVerticesCount() { return vc; }
 public float[] getVerticesX() { return vx; }
 public float[] getVerticesY() { return vy; }
 public float[] getVerticesZ() { return vz; }
 public int getFaceCount() { return fc; }
 public int[] getFaceIndices1() { return i1; }
 public int[] getFaceIndices2() { return i2; }
 public int[] getFaceIndices3() { return i3; }
 public byte[] getFaceTransparencies() { return trans; }
 public short[] getFaceTextures() { return tex; }
 public Model rotateY90Ccw() { return null; }
 public Model rotateY180Ccw() { return null; }
 public Model rotateY270Ccw() { return null; }
 public Model translate(int a0, int a1, int a2) { return null; }
 public Model scale(int a0, int a1, int a2) { return null; }
 public net.runelite.api.Model getModel() { return null; }
 public int getModelHeight() { return 0; }
 public void setModelHeight(int a0) {  }
 public int getAnimationHeightOffset() { return 0; }
 public int getRenderMode() { return 0; }
 public net.runelite.api.Node getNext() { return null; }
 public net.runelite.api.Node getPrevious() { return null; }
 public long getHash() { return 0; }
}
