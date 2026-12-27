package bench;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;
import rustup.RustBatch;
import rustup.RustUploader;

/** Uploads 200 distinct models per operation. */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 4, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 4, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Fork(1)
public class RustBench
{
	static final int MODELS = 200;

	/** ceiling: models already in native memory, one unchecked call for all of them. */
	@Param({"upstream", "staged", "pin", "copy", "unchecked", "ceiling"})
	String impl;

	/** faces per model, slash, share of faces with a texture */
	@Param({"60/0.0", "500/0.0", "500/0.2", "3000/0.0"})
	String shape;

	@Param({"temp", "priority"})
	String mode;

	final FakeModel[] models = new FakeModel[MODELS];
	final int[] xs = new int[MODELS], zs = new int[MODELS], os = new int[MODELS];
	final Gen.Proj projection = new Gen.Proj(6400, -800, 6400, .5, 1);
	Uploader uploader;
	RustBatch batch;
	IntBuffer opaque, alpha;

	@Setup
	public void setup()
	{
		int faces = Integer.parseInt(shape.split("/")[0]);
		double textured = Double.parseDouble(shape.split("/")[1]);
		opaque = ByteBuffer.allocateDirect(faces * 72).order(ByteOrder.nativeOrder()).asIntBuffer();
		alpha = ByteBuffer.allocateDirect(faces * 72).order(ByteOrder.nativeOrder()).asIntBuffer();
		switch (impl)
		{
			case "upstream":
				uploader = new upstream.Access();
				break;
			case "staged":
				uploader = new staged.Access();
				break;
			case "ceiling":
				batch = new RustBatch(MODELS);
				break;
			default:
				uploader = new RustUploader(impl);
		}
		Random r = new Random(1);
		for (int i = 0; i < MODELS; i++)
		{
			models[i] = Gen.model(r, faces, textured, i % 2 == 0, true, i % 10 == 0);
			xs[i] = 4000 + r.nextInt(4800);
			zs[i] = 4000 + r.nextInt(4800);
			os[i] = r.nextInt(2048);
			if (batch != null)
			{
				batch.keep(models[i], os[i], xs[i], 0, zs[i], 6400, -800, 6400);
			}
		}
		// Every variant must do the same amount of work
		long expected = 0;
		upstream.Access reference = new upstream.Access();
		for (int i = 0; i < MODELS; i++)
		{
			expected += one(reference, i);
		}
		if (upload() != expected)
		{
			throw new AssertionError(impl + " wrote a different amount");
		}
	}

	@Benchmark
	public long upload()
	{
		if (batch != null)
		{
			return batch.run(mode.equals("priority"), projection, opaque, alpha);
		}
		long n = 0;
		for (int i = 0; i < MODELS; i++)
		{
			n += one(uploader, i);
		}
		return n;
	}

	private int one(Uploader u, int i)
	{
		opaque.clear();
		alpha.clear();
		if (mode.equals("temp"))
		{
			u.temp(models[i], os[i], xs[i], 0, zs[i], 6400, -800, 6400, opaque);
		}
		else
		{
			u.sorted(projection, models[i], os[i], xs[i], 0, zs[i], 6400, -800, 6400, opaque, alpha, true);
		}
		return opaque.position() + alpha.position();
	}
}
