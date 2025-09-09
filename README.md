# JMH 基准测试项目

## 什么是 JMH？

JMH (Java Microbenchmark Harness) 是 OpenJDK 提供的 Java 微基准测试框架。它专门用于测量 Java 代码的性能，特别是在纳秒到毫秒级别的微基准测试。

### 为什么需要 JMH？

普通的性能测试往往不够准确，因为：
- **JVM 预热**：JIT 编译器需要时间优化代码
- **垃圾回收**：GC 会影响测试结果
- **死代码消除**：编译器可能优化掉未使用的代码
- **常量折叠**：编译器可能在编译时计算常量表达式

JMH 通过以下方式解决这些问题：
- 自动处理 JVM 预热
- 提供多种基准测试模式
- 防止编译器过度优化
- 统计学上的准确性

## 核心概念

### 基准测试模式 (@BenchmarkMode)
```java
@BenchmarkMode(Mode.Throughput)     // 吞吐量：ops/time
@BenchmarkMode(Mode.AverageTime)    // 平均时间：time/op
@BenchmarkMode(Mode.SampleTime)     // 采样时间：包含百分位数
@BenchmarkMode(Mode.SingleShotTime) // 单次执行时间
```

### 状态管理 (@State)
```java
@State(Scope.Thread)     // 每个线程一个实例
@State(Scope.Benchmark)  // 所有线程共享一个实例
@State(Scope.Group)      // 线程组共享一个实例
```

### 生命周期钩子
```java
@Setup(Level.Trial)      // 整个基准测试前执行一次
@Setup(Level.Iteration)  // 每次迭代前执行
@Setup(Level.Invocation) // 每次方法调用前执行

@TearDown(Level.Trial)   // 整个基准测试后执行一次
// ... 类似的层级
```

## 最佳实践

### 1. 防止死代码消除
```java
@Benchmark
public void testMethod(Blackhole bh) {
    int result = expensiveCalculation();
    bh.consume(result); // 防止 JIT 优化掉计算
}
```

### 2. 合理设置预热和测量
```java
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
```

### 3. 使用参数化测试
```java
@Param({"10", "100", "1000"})
public int size;

@Param({"true", "false"})
public boolean useCache;
```

### 4. 避免常见陷阱

**❌ 错误示例：**
```java
@Benchmark
public int badBenchmark() {
    return 42; // 会被编译器优化为常量
}
```

**✅ 正确示例：**
```java
@Benchmark
public void goodBenchmark(Blackhole bh) {
    int result = complexCalculation();
    bh.consume(result);
}
```

### 5. 合理的 Fork 设置
```java
@Fork(value = 1)              // 单进程，快速测试
@Fork(value = 3)              // 多进程，更准确的结果
@Fork(jvmArgs = "-server")    // 指定 JVM 参数
```

### 6. 选择合适的时间单位
```java
@OutputTimeUnit(TimeUnit.NANOSECONDS)   // 纳秒级操作
@OutputTimeUnit(TimeUnit.MICROSECONDS)  // 微秒级操作
@OutputTimeUnit(TimeUnit.MILLISECONDS)  // 毫秒级操作
```

## 运行基准测试

### 编译和打包
```bash
mvn clean package
```

### 运行所有基准测试
```bash
java -jar target/benchmarks.jar
```

### 运行特定基准测试
```bash
# 运行特定类的所有方法
java -jar target/benchmarks.jar RecordVsStringKeyBenchmark

# 运行匹配模式的方法
java -jar target/benchmarks.jar ".*record.*"

# 设置特定参数
java -jar target/benchmarks.jar -p size=10000 -p hitRate=1.0
```

### 常用运行参数
```bash
# 详细输出
java -jar target/benchmarks.jar -v EXTRA

# 输出结果到文件
java -jar target/benchmarks.jar -rf json -rff results.json

# 设置线程数
java -jar target/benchmarks.jar -t 4

# 快速测试（减少迭代次数）
java -jar target/benchmarks.jar -wi 1 -i 3 -f 1
```

## 结果解读

### 典型输出示例
```
Benchmark                                    Mode  Cnt     Score     Error   Units
RecordVsStringKeyBenchmark.lookup_record_key  thrpt   10  1234.567 ± 12.345  ops/ms
RecordVsStringKeyBenchmark.lookup_string_key  thrpt   10  1100.123 ± 15.678  ops/ms
```

- **Mode**: 测试模式 (thrpt = throughput)
- **Cnt**: 测量次数
- **Score**: 平均分数
- **Error**: 误差范围 (95% 置信区间)
- **Units**: 单位

### 性能对比分析
- 分数越高越好（吞吐量模式）
- 关注误差范围，小误差说明结果稳定
- 多次运行确保结果一致性
- 考虑实际业务场景的参数设置

## 注意事项

1. **环境一致性**：在相同的硬件和 JVM 版本下测试
2. **统计意义**：确保足够的迭代次数和 Fork 数量
3. **业务相关性**：测试参数要贴近实际使用场景
4. **基线对比**：建立性能基线，跟踪性能变化趋势
5. **资源隔离**：避免其他程序干扰测试结果

## JMH 使用场景和实例

### 1. 数据结构性能对比

**场景**：选择最优的集合类型
```java
@Benchmark
public boolean arrayListContains(Blackhole bh) {
    return arrayList.contains(searchElement);
}

@Benchmark  
public boolean hashSetContains(Blackhole bh) {
    return hashSet.contains(searchElement);
}

@Benchmark
public boolean treeSetContains(Blackhole bh) {
    return treeSet.contains(searchElement);
}
```

**适用情况**：
- 比较 ArrayList vs HashSet vs TreeSet 的查找性能
- 不同大小数据集下的性能表现
- 选择合适的数据结构优化应用性能

### 2. 算法实现对比

**场景**：比较不同排序算法
```java
@Benchmark
public int[] quickSort(Blackhole bh) {
    int[] copy = Arrays.copyOf(originalArray, originalArray.length);
    QuickSort.sort(copy);
    return copy;
}

@Benchmark
public int[] mergeSort(Blackhole bh) {
    int[] copy = Arrays.copyOf(originalArray, originalArray.length);
    MergeSort.sort(copy);
    return copy;
}

@Benchmark
public int[] parallelSort(Blackhole bh) {
    int[] copy = Arrays.copyOf(originalArray, originalArray.length);
    Arrays.parallelSort(copy);
    return copy;
}
```

### 3. 字符串操作优化

**场景**：字符串拼接性能对比
```java
@Benchmark
public String stringConcat() {
    String result = "";
    for (int i = 0; i < 1000; i++) {
        result += "item" + i;
    }
    return result;
}

@Benchmark
public String stringBuilder() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 1000; i++) {
        sb.append("item").append(i);
    }
    return sb.toString();
}

@Benchmark
public String stringBuffer() {
    StringBuffer sb = new StringBuffer();
    for (int i = 0; i < 1000; i++) {
        sb.append("item").append(i);
    }
    return sb.toString();
}
```

### 4. 序列化框架对比

**场景**：选择最佳序列化方案
```java
@Benchmark
public byte[] jacksonSerialize(Blackhole bh) throws Exception {
    return objectMapper.writeValueAsBytes(testObject);
}

@Benchmark
public byte[] protobufSerialize(Blackhole bh) throws Exception {
    return testProtoObject.toByteArray();
}

@Benchmark
public byte[] javaSerialize(Blackhole bh) throws Exception {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    ObjectOutputStream oos = new ObjectOutputStream(baos);
    oos.writeObject(testObject);
    return baos.toByteArray();
}
```

### 5. 缓存策略评估

**场景**：不同缓存实现的性能
```java
@State(Scope.Benchmark)
public class CacheBenchmark {
    private Cache<String, String> caffeineCache;
    private Cache<String, String> guavaCache;
    private Map<String, String> concurrentHashMap;
    
    @Benchmark
    public String caffeineGet() {
        return caffeineCache.getIfPresent(randomKey());
    }
    
    @Benchmark
    public String guavaGet() {
        return guavaCache.getIfPresent(randomKey());
    }
    
    @Benchmark
    public String concurrentMapGet() {
        return concurrentHashMap.get(randomKey());
    }
}
```

### 6. 并发性能测试

**场景**：线程安全集合的性能对比
```java
@Benchmark
@Group("concurrent")
@GroupThreads(4)
public void concurrentHashMapPut() {
    concurrentHashMap.put(randomKey(), randomValue());
}

@Benchmark
@Group("synchronized")  
@GroupThreads(4)
public void synchronizedMapPut() {
    synchronizedMap.put(randomKey(), randomValue());
}

@Benchmark
@Group("concurrent")
@GroupThreads(4) 
public String concurrentHashMapGet() {
    return concurrentHashMap.get(randomKey());
}
```

### 7. JVM 参数调优

**场景**：测试不同 GC 策略的影响
```java
@Fork(value = 1, jvmArgsAppend = {"-XX:+UseG1GC", "-Xms4g", "-Xmx4g"})
public class G1GCBenchmark {
    @Benchmark
    public void allocateObjects(Blackhole bh) {
        List<Object> objects = new ArrayList<>();
        for (int i = 0; i < 10000; i++) {
            objects.add(new LargeObject());
        }
        bh.consume(objects);
    }
}

@Fork(value = 1, jvmArgsAppend = {"-XX:+UseZGC", "-Xms4g", "-Xmx4g"})
public class ZGCBenchmark {
    // 相同的基准测试方法
}
```

### 8. 数据库访问优化

**场景**：不同数据访问方式的性能
```java
@Benchmark
public List<User> jdbcQuery() throws SQLException {
    return jdbcTemplate.query("SELECT * FROM users WHERE active = ?", 
                             new Object[]{true}, userRowMapper);
}

@Benchmark
public List<User> jpaQuery() {
    return entityManager.createQuery("SELECT u FROM User u WHERE u.active = true", User.class)
                       .getResultList();
}

@Benchmark
public List<User> mybatisQuery() {
    return userMapper.findActiveUsers();
}
```

### 9. 正则表达式性能

**场景**：编译 vs 预编译正则表达式
```java
@State(Scope.Benchmark)
public class RegexBenchmark {
    private final Pattern compiledPattern = Pattern.compile("\\d{3}-\\d{2}-\\d{4}");
    private final String testString = "123-45-6789";
    
    @Benchmark
    public boolean compiledRegex() {
        return compiledPattern.matcher(testString).matches();
    }
    
    @Benchmark
    public boolean dynamicRegex() {
        return testString.matches("\\d{3}-\\d{2}-\\d{4}");
    }
}
```

### 10. 内存分配模式

**场景**：对象池 vs 直接创建
```java
@Benchmark
public StringBuilder directCreation() {
    StringBuilder sb = new StringBuilder();
    sb.append("Hello World");
    return sb;
}

@Benchmark
public StringBuilder objectPool() {
    StringBuilder sb = stringBuilderPool.borrowObject();
    try {
        sb.setLength(0); // 重置
        sb.append("Hello World");
        return sb;
    } finally {
        stringBuilderPool.returnObject(sb);
    }
}
```

## 实际应用场景

### 性能回归检测
```bash
# 建立性能基线
java -jar target/benchmarks.jar -rf json -rff baseline.json

# 代码变更后重新测试
java -jar target/benchmarks.jar -rf json -rff current.json

# 对比结果，检测性能回归
```

### A/B 测试不同实现
```java
@Param({"v1", "v2", "v3"})
public String implementation;

@Benchmark
public Result testImplementation() {
    switch (implementation) {
        case "v1": return algorithmV1.process(input);
        case "v2": return algorithmV2.process(input);  
        case "v3": return algorithmV3.process(input);
        default: throw new IllegalArgumentException();
    }
}
```

### 容量规划和性能预测
```java
@Param({"1000", "10000", "100000", "1000000"})
public int dataSize;

@Benchmark
public void processData() {
    // 测试不同数据量下的性能表现
    // 用于预测生产环境性能
}
```

## 本项目示例：Record vs String 键性能对比

### 项目概述

本项目是一个完整的 JMH 基准测试示例，比较了 Java Record 和 String 作为 HashMap 键的性能差异。通过系统性的测试，帮助开发者在实际项目中做出更好的技术选择。

### 测试场景

项目测试了以下维度的性能表现：

**数据规模**：
- 小型数据集：10,000 条记录
- 中型数据集：100,000 条记录  
- 大型数据集：1,000,000 条记录

**缓存命中率**：
- 100% 命中：模拟热点数据访问
- 50% 命中：模拟混合访问模式
- 0% 命中：模拟冷数据或缓存失效场景

**测试指标**：
- 吞吐量测试：每毫秒操作数 (ops/ms)
- 1,000,000 次查找操作的总体性能

### 运行环境要求

**Java 版本**：
- JDK 17 或更高版本（项目使用了 Record 特性）
- 推荐使用 Oracle JDK 或 OpenJDK

**构建工具**：
- Apache Maven 3.6+ 
- 确保 Maven 已正确配置并能访问中央仓库

**系统要求**：
- 内存：至少 4GB 可用内存（JVM 配置为 2GB 堆内存）
- CPU：多核处理器推荐（测试会进行多次 Fork）
- 操作系统：Windows、macOS、Linux 均可

**环境检查**：
```bash
# 检查 Java 版本
java -version

# 检查 Maven 版本  
mvn -version

# 检查可用内存
free -h  # Linux/macOS
# 或在 Windows 任务管理器中查看
```

### 快速开始

#### 1. 克隆或下载项目
```bash
git clone <repository-url>
cd record-vs-string-key
```

#### 2. 编译项目
```bash
mvn clean compile
```

#### 3. 运行完整基准测试
```bash
mvn clean package
java -jar target/benchmarks.jar
```

#### 4. 快速测试（减少运行时间）
```bash
# 快速验证（每个参数组合只运行 1 次迭代）
java -jar target/benchmarks.jar -wi 1 -i 1 -f 1

# 测试特定场景
java -jar target/benchmarks.jar -p size=10000 -p hitRate=1.0
```

### 自定义测试参数

#### 修改测试规模
编辑 `src/main/java/bench/RecordVsStringKeyBenchmark.java`：

```java
// 修改数据集大小
@Param({"1000", "10000", "50000"})  // 自定义大小
public int size;

// 修改查找次数
@Param({"100000", "500000"})        // 自定义查找次数  
public int lookups;

// 修改命中率
@Param({"0.8", "0.9", "1.0"})       // 自定义命中率
public double hitRate;
```

#### 调整 JVM 参数
```java
@Fork(value = 1, jvmArgsAppend = {
    "-Xms4g", "-Xmx4g",           // 增加堆内存
    "-XX:+UseG1GC",               // 使用 G1 垃圾收集器
    "-XX:+PrintGCDetails"         // 打印 GC 详情
})
```

### 结果输出和分析

#### 保存结果到文件
```bash
# 输出 JSON 格式结果
java -jar target/benchmarks.jar -rf json -rff results.json

# 输出 CSV 格式结果  
java -jar target/benchmarks.jar -rf csv -rff results.csv

# 详细输出模式
java -jar target/benchmarks.jar -v EXTRA
```

#### 结果解读示例
```
Benchmark                                     (hitRate)  (size)   Mode  Cnt  Score    Error   Units
RecordVsStringKeyBenchmark.lookup_record_key        1.0   10000  thrpt   10  0.210 ±  0.009  ops/ms
RecordVsStringKeyBenchmark.lookup_string_key        1.0   10000  thrpt   10  0.047 ±  0.003  ops/ms
```

**关键指标说明**：
- **Score**: 平均吞吐量，数值越高越好
- **Error**: 95% 置信区间，数值越小说明结果越稳定  
- **Cnt**: 测量次数，默认 10 次
- **Mode**: thrpt 表示吞吐量模式

### 项目结构
```
record-vs-string-key/
├── pom.xml                           # Maven 配置文件
├── README.md                         # 项目文档
├── src/
│   └── main/
│       └── java/
│           └── bench/
│               └── RecordVsStringKeyBenchmark.java  # 基准测试类
└── target/
    └── benchmarks.jar               # 可执行的基准测试 JAR
```

### 常见问题

**Q: 运行时出现 OutOfMemoryError**
A: 增加 JVM 堆内存：`-Xms4g -Xmx4g`

**Q: 测试运行时间太长**  
A: 使用快速模式：`-wi 1 -i 3 -f 1`

**Q: 想测试不同的 JVM 版本**
A: 使用不同的 JAVA_HOME 运行测试

**Q: 如何比较不同代码版本的性能**
A: 建立基线文件，使用版本控制跟踪性能变化

### 扩展实验

基于本项目，你可以进一步探索：

1. **添加其他键类型**：测试 Integer、Long、自定义类等
2. **不同 Map 实现**：ConcurrentHashMap、LinkedHashMap 等  
3. **内存使用分析**：使用 `-prof gc` 分析垃圾回收
4. **CPU 热点分析**：使用 `-prof perf` 或 `-prof async` 

### 实际应用价值

这种对比测试在以下场景特别有用：
- **缓存系统设计**：选择最优的键类型
- **高频查找优化**：API 响应时间优化
- **内存敏感应用**：在性能和内存使用间找平衡
- **代码重构决策**：量化不同实现方案的性能差异

通过系统性的基准测试，可以避免基于直觉的性能假设，做出数据驱动的技术决策。