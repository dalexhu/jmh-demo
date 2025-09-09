package bench;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.Throughput)      // Throughput: ops/second
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 5, time = 1)    // Warmup
@Measurement(iterations = 10, time = 1)
@Fork(value = 1, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
@State(Scope.Benchmark)
public class RecordVsStringKeyBenchmark {

    // Composite key record (Java 16+)
    public record UserKey(int userId, int regionId, String dept) {}

    @Param({"10000", "100000", "1000000"})
    public int size;                  // Number of entries in Map

    // Number of lookups (each benchmark loops from here)
    @Param({"1000000"})
    public int lookups;

    // Hit rate (1.0 = all hits, 0.0 = all misses)
    @Param({"1.0", "0.5", "0.0"})
    public double hitRate;

    private Map<UserKey, Integer> recordMap;
    private Map<String, Integer> stringMap;

    // Pre-generated "hit/miss" lookup keys
    private UserKey[] recordProbeKeys;
    private String[] stringProbeKeys;

    // Delimiter rule for constructing string keys (simulating common concatenation)
    private static String toStringKey(int userId, int regionId, String dept) {
        // Note: In real code, ensure delimiter doesn't appear in dept, otherwise escaping is needed
        return userId + "|" + regionId + "|" + dept;
    }

    @Setup(Level.Trial)
    public void setup() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        recordMap = new HashMap<>(size * 2);
        stringMap = new HashMap<>(size * 2);

        // Fixed department values to simulate real business scenarios
        String[] depts = {"sales", "marketing", "finance", "ops", "rd", "hr", "support"};

        // 1) Build Map data
        for (int i = 0; i < size; i++) {
            int userId = i;                          // Unique
            int regionId = rnd.nextInt(1, 5000);     // Relatively random
            String dept = depts[rnd.nextInt(depts.length)];

            UserKey k = new UserKey(userId, regionId, dept);
            String  s = toStringKey(userId, regionId, dept);
            recordMap.put(k, i);
            stringMap.put(s, i);
        }

        // 2) Prepare lookup keys: generate hit keys according to hitRate ratio, rest are miss keys
        recordProbeKeys = new UserKey[lookups];
        stringProbeKeys = new String[lookups];

        int hits = (int) Math.round(lookups * hitRate);
        int misses = lookups - hits;

        // Hits: sample from existing keys
        List<UserKey> existingKeys = new ArrayList<>(recordMap.keySet());
        for (int i = 0; i < hits; i++) {
            UserKey k = existingKeys.get(rnd.nextInt(existingKeys.size()));
            recordProbeKeys[i] = k;
            stringProbeKeys[i] = toStringKey(k.userId(), k.regionId(), k.dept());
        }

        // Misses: construct keys that won't collide with existing entries (use negative userId domain)
        for (int i = 0; i < misses; i++) {
            int userId = -1 - i;                     // Ensure no conflict with 0..size-1
            int regionId = rnd.nextInt(1, 5000);
            String dept = depts[rnd.nextInt(depts.length)];
            recordProbeKeys[hits + i] = new UserKey(userId, regionId, dept);
            stringProbeKeys[hits + i] = toStringKey(userId, regionId, dept);
        }

        // Shuffle probes to avoid sequential locality bias
        shuffleInSync(recordProbeKeys, stringProbeKeys, rnd);
    }

    private static void shuffleInSync(Object[] a, Object[] b, Random rnd) {
        for (int i = a.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            Object ta = a[i]; a[i] = a[j]; a[j] = ta;
            Object tb = b[i]; b[i] = b[j]; b[j] = tb;
        }
    }

    @Benchmark
    public void lookup_record_key(Blackhole bh) {
        int sum = 0;
        for (int i = 0; i < recordProbeKeys.length; i++) {
            Integer v = recordMap.get(recordProbeKeys[i]);
            // Accumulate to avoid JIT elimination
            sum += (v == null ? 0 : v);
        }
        bh.consume(sum);
    }

    @Benchmark
    public void lookup_string_key(Blackhole bh) {
        int sum = 0;
        for (int i = 0; i < stringProbeKeys.length; i++) {
            Integer v = stringMap.get(stringProbeKeys[i]);
            sum += (v == null ? 0 : v);
        }
        bh.consume(sum);
    }
}