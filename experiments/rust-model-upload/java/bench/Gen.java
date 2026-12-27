package bench;
import java.util.*; import net.runelite.api.*;
public class Gen {
 /** Closed-ish strip mesh on an ellipsoid, so about half of the faces are back facing. */
 static FakeModel model(Random r, int faces, double texturedFrac, boolean trans, boolean pri, boolean override) {
  FakeModel m = new FakeModel(); m.fc = faces; int rings = Math.max(3, (int) Math.sqrt(faces / 4.0)), seg = Math.max(3, rings);
  m.vc = Math.min(6500, (rings + 1) * seg); m.vx = new float[m.vc]; m.vy = new float[m.vc]; m.vz = new float[m.vc];
  for (int v = 0; v < m.vc; v++) { int ring = v / seg; double th = Math.PI * ring / rings, ph = 2 * Math.PI * (v % seg) / seg;
   m.vx[v] = (int) (60 * Math.sin(th) * Math.cos(ph) + r.nextInt(3)); m.vy[v] = (int) (-100 + 100 * Math.cos(th)); m.vz[v] = (int) (60 * Math.sin(th) * Math.sin(ph) + r.nextInt(3)); }
  m.i1 = new int[faces]; m.i2 = new int[faces]; m.i3 = new int[faces]; m.c1 = new int[faces]; m.c2 = new int[faces]; m.c3 = new int[faces];
  if (trans) m.trans = new byte[faces]; if (pri) m.pri = new byte[faces]; m.bias = r.nextBoolean() ? new byte[faces] : null;
  if (texturedFrac > 0) { m.tex = new short[faces]; m.tf = new byte[faces]; m.t1 = new int[8]; m.t2 = new int[8]; m.t3 = new int[8];
   for (int i = 0; i < 8; i++) { m.t1[i] = r.nextInt(m.vc); m.t2[i] = r.nextInt(m.vc); m.t3[i] = r.nextInt(m.vc); } }
  for (int f = 0; f < faces; f++) { int q = f / 2 % (rings * seg), ring = q / seg, s = q % seg;
   int a = ring * seg + s, b = ring * seg + (s + 1) % seg, c = a + seg, d = b + seg; int[] t = (f & 1) == 0 ? new int[]{a, b, c} : new int[]{b, d, c};
   m.i1[f] = t[0] % m.vc; m.i2[f] = t[1] % m.vc; m.i3[f] = t[2] % m.vc;
   m.c1[f] = r.nextInt(65536); m.c2[f] = r.nextInt(65536); int k = r.nextInt(100); m.c3[f] = k < 20 ? -1 : k < 23 ? -2 : r.nextInt(65536);
   if (trans && r.nextInt(5) == 0) m.trans[f] = (byte) r.nextInt(256); if (pri) m.pri[f] = (byte) r.nextInt(12); if (m.bias != null) m.bias[f] = (byte) r.nextInt(12);
   if (m.tex != null) { boolean tx = r.nextDouble() < texturedFrac; m.tex[f] = (short) (tx ? r.nextInt(100) : -1); m.tf[f] = (byte) (tx && r.nextInt(3) > 0 ? r.nextInt(8) : -1); } }
  if (override) { m.oa = (byte) (1 + r.nextInt(100)); m.oh = (byte) r.nextInt(64); m.os = (byte) r.nextInt(8); m.ol = (byte) r.nextInt(127); }
  double mr = 0; for (int v = 0; v < m.vc; v++) mr = Math.max(mr, Math.sqrt(m.vx[v] * m.vx[v] + m.vy[v] * m.vy[v] + m.vz[v] * m.vz[v]));
  m.radius = (int) mr + 4; m.diameter = m.radius * 2 + 4; return m; }
 /** The projection's constants, for native code. The real client would pass its 4x4 matrix. */
 public static float[] matrix(Projection p) { return ((Proj) p).constants; }
 /** Yaw/pitch camera projection returning view space x, y and depth. */
 static class Proj implements Projection { final float cx, cy, cz, ps, pc, ys, yc; final float[] constants;
  Proj(float cx, float cy, float cz, double pitch, double yaw) { this.cx = cx; this.cy = cy; this.cz = cz; ps = (float) Math.sin(pitch); pc = (float) Math.cos(pitch); ys = (float) Math.sin(yaw); yc = (float) Math.cos(yaw); constants = new float[]{cx, cy, cz, ps, pc, ys, yc}; }
  public float[] project(float x, float y, float z) { return project(x, y, z, new float[3]); }
  public float[] project(float x, float y, float z, float[] o) { x -= cx; y -= cy; z -= cz; float a = x * yc + z * ys, b = z * yc - x * ys; o[0] = a; o[1] = y * pc - b * ps; o[2] = y * ps + b * pc; return o; } }
}
