package bench;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ByteOrder;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;
import rustup.RustBatch;
import rustup.RustUploader;

/** What crossing into Rust costs before any useful work. */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 4, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 4, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Fork(1)
public class BoundaryBench
{
	final RustUploader pin = new RustUploader("pin");
	final IntBuffer out = ByteBuffer.allocateDirect(1 << 16).order(ByteOrder.nativeOrder()).asIntBuffer();
	/** All 17 arrays present, and no faces or vertices to process. */
	final FakeModel empty = Gen.model(new Random(1), 60, .2, true, true, false);

	@Setup
	public void setup()
	{
		empty.fc = empty.vc = 0;
	}

	@Benchmark
	public void emptyCall()
	{
		RustBatch.nothing();
	}

	@Benchmark
	public int modelCall()
	{
		out.clear();
		pin.temp(empty, 100, 0, 0, 0, 0, 0, 0, out);
		return out.position();
	}
}
