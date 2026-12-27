package rustup;

import java.nio.IntBuffer;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Projection;

/**
 * Upper bound for a Rust engine: the models already live in native memory, there is one call per frame, and there
 * are no bounds checks. The real client cannot do this, because it owns the model arrays and animates them in Java.
 */
public class RustBatch
{
	private final long state = Native.create();
	private final float[] rotations;
	private int count;

	public RustBatch(int models)
	{
		rotations = new float[models * 2];
	}

	public void keep(Model m, int o, int x, int y, int z, int cx, int cy, int cz)
	{
		int[] head = new int[Native.HEAD];
		RustUploader.head(head, m, o, x, y, z, cx, cy, cz);
		Native.keep(state, head, new Object[]{
			m.getVerticesX(), m.getVerticesY(), m.getVerticesZ(),
			m.getFaceIndices1(), m.getFaceIndices2(), m.getFaceIndices3(),
			m.getFaceColors1(), m.getFaceColors2(), m.getFaceColors3(),
			m.getFaceTransparencies(), m.getFaceTextures(), m.getFaceBias(), m.getTextureFaces(),
			m.getTexIndices1(), m.getTexIndices2(), m.getTexIndices3(), m.getFaceRenderPriorities()});
		rotations[count * 2] = Perspective.SINEF[o];
		rotations[count * 2 + 1] = Perspective.COSINEF[o];
		count++;
	}

	public long run(boolean sorted, Projection p, IntBuffer opaque, IntBuffer alpha)
	{
		return Native.batch(state, sorted ? Native.PRIORITY : Native.TEMP, rotations, bench.Gen.matrix(p),
			Native.address(opaque), opaque.capacity(), Native.address(alpha), alpha.capacity());
	}

	public static void nothing()
	{
		Native.nothing();
	}
}
