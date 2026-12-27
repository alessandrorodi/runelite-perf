package bench;

/** Time of each operation from a cold JVM, without JMH's harness around it. Usage: ColdStart impl mode shape seconds */
public class ColdStart
{
	public static void main(String[] a)
	{
		RustBench b = new RustBench();
		b.impl = a[0];
		b.mode = a[1];
		b.shape = a[2];
		b.setup();
		double seconds = Double.parseDouble(a[3]);
		long start = System.nanoTime(), t = start;
		StringBuilder s = new StringBuilder();
		double next = 0, sum = 0;
		int n = 0;
		while (t - start < seconds * 1e9)
		{
			b.upload();
			long now = System.nanoTime();
			sum += (now - t) / 1e6;
			n++;
			t = now;
			if ((now - start) / 1e9 >= next + .5)
			{
				s.append(String.format(" %.1f", sum / n));
				sum = n = 0;
				next += .5;
			}
		}
		System.out.println(String.join(" ", a) + ", mean ms per 200 models in each half second:" + s);
	}
}
