package rustup;

import java.nio.Buffer;

final class Native
{
	static final int PIN = 0, PIN_UNCHECKED = 1, COPY = 2;
	static final int TEMP = 0, SORTED = 1, PRIORITY = 2;
	static final int HEAD = 16;

	static
	{
		System.load(System.getProperty("rustup.lib"));
	}

	static native long create();

	static native long upload(long state, int access, int mode, float sin, float cos, int[] head, float[] proj,
		long opaque, int opaqueCap, long alpha, int alphaCap,
		float[] x, float[] y, float[] z, int[] i1, int[] i2, int[] i3, int[] c1, int[] c2, int[] c3,
		byte[] transparencies, short[] textures, byte[] bias, byte[] textureFaces, int[] t1, int[] t2, int[] t3,
		byte[] priorities);

	static native void keep(long state, int[] head, Object[] arrays);

	static native long batch(long state, int mode, float[] rotations, float[] proj,
		long opaque, int opaqueCap, long alpha, int alphaCap);

	static native long address(Buffer buffer);

	static native void nothing();
}
