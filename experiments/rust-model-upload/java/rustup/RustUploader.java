package rustup;

import java.nio.IntBuffer;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Projection;

/** One JNI call per model. Falls back to the staged Java uploader when the native code refuses an input. */
public class RustUploader implements bench.Uploader
{
	private final int access;
	private final long state = Native.create();
	private final int[] head = new int[Native.HEAD];
	private final bench.Uploader fallback = new staged.Access();
	private IntBuffer opaque, alpha;
	private long opaqueAddress, alphaAddress;
	public int fallbacks;

	public RustUploader(String access)
	{
		this.access = access.equals("copy") ? Native.COPY : access.equals("unchecked") ? Native.PIN_UNCHECKED : Native.PIN;
	}

	@Override
	public void temp(Model m, int o, int x, int y, int z, int cx, int cy, int cz, IntBuffer b)
	{
		if (!upload(Native.TEMP, null, m, o, x, y, z, cx, cy, cz, b, null))
		{
			fallback.temp(m, o, x, y, z, cx, cy, cz, b);
		}
	}

	@Override
	public void sorted(Projection p, Model m, int o, int x, int y, int z, int cx, int cy, int cz,
		IntBuffer b, IntBuffer a, boolean pri)
	{
		if (!upload(pri ? Native.PRIORITY : Native.SORTED, p, m, o, x, y, z, cx, cy, cz, b, a))
		{
			fallback.sorted(p, m, o, x, y, z, cx, cy, cz, b, a, pri);
		}
	}

	private boolean upload(int mode, Projection p, Model m, int o, int x, int y, int z, int cx, int cy, int cz,
		IntBuffer b, IntBuffer a)
	{
		// The client would record these once, when it maps the buffer
		if (b != opaque)
		{
			opaque = b;
			opaqueAddress = Native.address(b);
		}
		if (a != alpha)
		{
			alpha = a;
			alphaAddress = a == null ? 0 : Native.address(a);
		}

		head(head, m, o, x, y, z, cx, cy, cz);
		long n = Native.upload(state, access, mode, Perspective.SINEF[o], Perspective.COSINEF[o], head,
			p == null ? null : bench.Gen.matrix(p),
			opaqueAddress + b.position() * 4L, b.remaining(),
			a == null ? 0 : alphaAddress + a.position() * 4L, a == null ? 0 : a.remaining(),
			m.getVerticesX(), m.getVerticesY(), m.getVerticesZ(),
			m.getFaceIndices1(), m.getFaceIndices2(), m.getFaceIndices3(),
			m.getFaceColors1(), m.getFaceColors2(), m.getFaceColors3(),
			m.getFaceTransparencies(), m.getFaceTextures(), m.getFaceBias(), m.getTextureFaces(),
			m.getTexIndices1(), m.getTexIndices2(), m.getTexIndices3(), m.getFaceRenderPriorities());
		if (n < 0)
		{
			fallbacks++;
			return false;
		}
		b.position(b.position() + (int) (n >> 32));
		if (a != null)
		{
			a.position(a.position() + (int) n);
		}
		return true;
	}

	static void head(int[] h, Model m, int o, int x, int y, int z, int cx, int cy, int cz)
	{
		cx -= x;
		cy -= y;
		cz -= z;
		if (o != 0)
		{
			int inverse = (2048 - o) & 2047;
			int sin = Perspective.SINE[inverse];
			int cos = Perspective.COSINE[inverse];
			int cx0 = cx;
			cx = cz * sin + cx0 * cos >> 16;
			cz = cz * cos - cx0 * sin >> 16;
		}
		h[0] = m.getVerticesCount();
		h[1] = m.getFaceCount();
		h[2] = m.getRadius();
		h[3] = m.getDiameter();
		h[4] = m.getTransparency();
		h[5] = m.getOverrideAmount();
		h[6] = m.getOverrideHue();
		h[7] = m.getOverrideSaturation();
		h[8] = m.getOverrideLuminance();
		h[9] = o;
		h[10] = x;
		h[11] = y;
		h[12] = z;
		h[13] = cx;
		h[14] = cy;
		h[15] = cz;
	}
}
