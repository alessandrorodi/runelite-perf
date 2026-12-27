package bench;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.Random;
import rustup.RustUploader;

/** Randomized differential test: upstream, staged Java and Rust must write identical ints, or throw alike. */
public class Diff
{
	public static void main(String[] args)
	{
		Uploader base = new upstream.Access();
		String[] names = {"staged", "pin", "copy", "unchecked"};
		Uploader[] others = {new staged.Access(), new RustUploader("pin"), new RustUploader("copy"), new RustUploader("unchecked")};
		IntBuffer[] b = new IntBuffer[4];
		for (int i = 0; i < b.length; i++)
		{
			b[i] = ByteBuffer.allocateDirect(4 << 20).order(ByteOrder.nativeOrder()).asIntBuffer();
		}
		Random r = new Random(42);
		int n = 20000, thrown = 0;
		long ints = 0, alpha = 0;
		for (int i = 0; i < n; i++)
		{
			int faces = i % 50 == 0 ? 8192 + r.nextInt(500) : 1 + r.nextInt(i % 5 == 0 ? 6000 : 600);
			boolean temp = r.nextInt(3) == 0, pri = r.nextBoolean(), close = r.nextInt(4) == 0;
			FakeModel m = Gen.model(r, faces, r.nextInt(3) * .3, r.nextBoolean(), r.nextInt(3) > 0, r.nextInt(3) == 0);
			if (!temp)
			{
				m.mtrans = (byte) (r.nextInt(3) == 0 ? r.nextInt(256) : 0);
			}
			if (i % 500 == 7)
			{
				m.i1[faces / 2] = 7000; // no such vertex: Java throws, and Rust has to hand over to Java
				m.c3[faces / 2] = 0;
			}
			int o = r.nextInt(4) == 0 ? 0 : r.nextInt(2048), cx = 6400, cy = -800, cz = 6400;
			int x = cx + r.nextInt(close ? 200 : 6000) - (close ? 100 : 3000);
			int y = close ? cy + r.nextInt(200) : -r.nextInt(400);
			int z = cz + r.nextInt(close ? 200 : 6000) - (close ? 100 : 3000);
			Gen.Proj p = new Gen.Proj(cx, cy, cz, r.nextDouble() * 1.2, r.nextDouble() * 6.28);
			String expected = run(base, temp, p, m, o, x, y, z, cx, cy, cz, b[0], b[1], pri);
			if (!expected.isEmpty())
			{
				thrown++;
			}
			for (int k = 0; k < others.length; k++)
			{
				if (!expected.isEmpty() && names[k].equals("unchecked"))
				{
					continue; // out of range input is undefined behaviour here
				}
				String got = run(others[k], temp, p, m, o, x, y, z, cx, cy, cz, b[2], b[3], pri);
				if (!got.equals(expected) || expected.isEmpty() && (!b[0].equals(b[2]) || !b[1].equals(b[3])))
				{
					throw new AssertionError(names[k] + " differs at case " + i + " temp=" + temp + " pri=" + pri + " faces="
						+ faces + " '" + expected + "' '" + got + "' " + b[0] + b[2] + b[1] + b[3]);
				}
			}
			ints += b[0].limit() + b[1].limit();
			alpha += b[1].limit();
		}
		System.out.println("OK " + n + " models, " + ints + " ints equal, " + alpha + " of them alpha, " + thrown
			+ " threw in all, Rust fallbacks " + ((RustUploader) others[1]).fallbacks);
	}

	private static String run(Uploader u, boolean temp, Gen.Proj p, FakeModel m, int o, int x, int y, int z,
		int cx, int cy, int cz, IntBuffer opaque, IntBuffer alpha, boolean pri)
	{
		opaque.clear();
		alpha.clear();
		String error = "";
		try
		{
			if (temp)
			{
				u.temp(m, o, x, y, z, cx, cy, cz, opaque);
			}
			else
			{
				u.sorted(p, m, o, x, y, z, cx, cy, cz, opaque, alpha, pri);
			}
		}
		catch (Exception e)
		{
			error = e.getClass().getName();
		}
		opaque.flip();
		alpha.flip();
		return error;
	}
}
