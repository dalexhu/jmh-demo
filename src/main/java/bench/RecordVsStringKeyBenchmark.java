package bench;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.Throughput)      // 吞吐量：ops/second
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 5, time = 1)    // 预热
@Measurement(iterations = 10, time = 1)
@Fork(value = 1, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
@State(Scope.Benchmark)
public class RecordVsStringKeyBenchmark {

    // 组合 key 的 record（Java 16+）
    public record UserKey(int userId, int regionId, String dept) {}

    @Param({"10000", "100000", "1000000"})
    public int size;                  // Map 中的条目数

    // 查找次数（每次基准从这里循环）
    @Param({"1000000"})
    public int lookups;

    // 命中率（1.0 = 全命中，0.0 = 全未命中）
    @Param({"1.0", "0.5", "0.0"})
    public double hitRate;

    private Map<UserKey, Integer> recordMap;
    private Map<String, Integer> stringMap;

    // 预先生成的“命中/未命中”查找键
    private UserKey[] recordProbeKeys;
    private String[] stringProbeKeys;

    // 用于构造字符串 key 的分隔规则（模拟常见拼接）
    private static String toStringKey(int userId, int regionId, String dept) {
        // 注意：真实代码里需要确保分隔符不会出现在 dept 里，否则需要转义
        return userId + "|" + regionId + "|" + dept;
    }

    @Setup(Level.Trial)
    public void setup() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        recordMap = new HashMap<>(size * 2);
        stringMap = new HashMap<>(size * 2);

        // 固定若干个 dept 值，模拟真实业务
        String[] depts = {"sales", "marketing", "finance", "ops", "rd", "hr", "support"};

        // 1) 构建 Map 数据
        for (int i = 0; i < size; i++) {
            int userId = i;                          // 唯一
            int regionId = rnd.nextInt(1, 5000);     // 相对随机
            String dept = depts[rnd.nextInt(depts.length)];

            UserKey k = new UserKey(userId, regionId, dept);
            String  s = toStringKey(userId, regionId, dept);
            recordMap.put(k, i);
            stringMap.put(s, i);
        }

        // 2) 准备查找键：按照 hitRate 比例生成命中键，其余生成未命中键
        recordProbeKeys = new UserKey[lookups];
        stringProbeKeys = new String[lookups];

        int hits = (int) Math.round(lookups * hitRate);
        int misses = lookups - hits;

        // 命中：从已有 key 中抽样
        List<UserKey> existingKeys = new ArrayList<>(recordMap.keySet());
        for (int i = 0; i < hits; i++) {
            UserKey k = existingKeys.get(rnd.nextInt(existingKeys.size()));
            recordProbeKeys[i] = k;
            stringProbeKeys[i] = toStringKey(k.userId(), k.regionId(), k.dept());
        }

        // 未命中：构造不会与现有条目撞上的键（userId 取负数域）
        for (int i = 0; i < misses; i++) {
            int userId = -1 - i;                     // 保证不与 0..size-1 冲突
            int regionId = rnd.nextInt(1, 5000);
            String dept = depts[rnd.nextInt(depts.length)];
            recordProbeKeys[hits + i] = new UserKey(userId, regionId, dept);
            stringProbeKeys[hits + i] = toStringKey(userId, regionId, dept);
        }

        // 打乱探针，避免连续局部性偏差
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
            // 累加避免 JIT 消除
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