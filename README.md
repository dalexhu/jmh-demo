# JMH Benchmark Project

## What is JMH?

JMH (Java Microbenchmark Harness) is a Java microbenchmarking framework provided by OpenJDK. It is specifically designed to measure Java code performance, particularly for microbenchmarks at the nanosecond to millisecond level.

### Why do we need JMH?

Regular performance testing is often inaccurate because of:
- **JVM Warmup**: JIT compiler needs time to optimize code
- **Garbage Collection**: GC affects test results
- **Dead Code Elimination**: Compiler may optimize away unused code
- **Constant Folding**: Compiler may calculate constant expressions at compile time

JMH solves these problems by:
- Automatically handling JVM warmup
- Providing multiple benchmark modes
- Preventing excessive compiler optimization
- Ensuring statistical accuracy

## Core Concepts

### Benchmark Modes (@BenchmarkMode)
```java
@BenchmarkMode(Mode.Throughput)     // Throughput: ops/time
@BenchmarkMode(Mode.AverageTime)    // Average time: time/op
@BenchmarkMode(Mode.SampleTime)     // Sample time: includes percentiles
@BenchmarkMode(Mode.SingleShotTime) // Single execution time
```

### State Management (@State)
```java
@State(Scope.Thread)     // One instance per thread
@State(Scope.Benchmark)  // Shared instance across all threads
@State(Scope.Group)      // Shared instance within thread group
```

### Lifecycle Hooks
```java
@Setup(Level.Trial)      // Execute once before entire benchmark
@Setup(Level.Iteration)  // Execute before each iteration
@Setup(Level.Invocation) // Execute before each method call

@TearDown(Level.Trial)   // Execute once after entire benchmark
// ... similar levels
```

## Best Practices

### 1. Prevent Dead Code Elimination
```java
@Benchmark
public void testMethod(Blackhole bh) {
    int result = expensiveCalculation();
    bh.consume(result); // Prevent JIT from optimizing away the calculation
}
```

### 2. Proper Warmup and Measurement Settings
```java
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
```

### 3. Use Parameterized Tests
```java
@Param({"10", "100", "1000"})
public int size;

@Param({"true", "false"})
public boolean useCache;
```

### 4. Avoid Common Pitfalls

**❌ Bad Example:**
```java
@Benchmark
public int badBenchmark() {
    return 42; // Will be optimized to constant by compiler
}
```

**✅ Good Example:**
```java
@Benchmark
public void goodBenchmark(Blackhole bh) {
    int result = complexCalculation();
    bh.consume(result);
}
```

### 5. Proper Fork Settings
```java
@Fork(value = 1)              // Single process, fast testing
@Fork(value = 3)              // Multiple processes, more accurate results
@Fork(jvmArgs = "-server")    // Specify JVM parameters
```

### 6. Choose Appropriate Time Units
```java
@OutputTimeUnit(TimeUnit.NANOSECONDS)   // Nanosecond-level operations
@OutputTimeUnit(TimeUnit.MICROSECONDS)  // Microsecond-level operations
@OutputTimeUnit(TimeUnit.MILLISECONDS)  // Millisecond-level operations
```

## Running Benchmarks

### Compile and Package
```bash
mvn clean package
```

### Run All Benchmarks
```bash
java -jar target/benchmarks.jar
```

### Run Specific Benchmarks
```bash
# Run all methods of a specific class
java -jar target/benchmarks.jar RecordVsStringKeyBenchmark

# Run methods matching a pattern
java -jar target/benchmarks.jar ".*record.*"

# Set specific parameters
java -jar target/benchmarks.jar -p size=10000 -p hitRate=1.0
```

### Common Runtime Parameters
```bash
# Verbose output
java -jar target/benchmarks.jar -v EXTRA

# Output results to file
java -jar target/benchmarks.jar -rf json -rff results.json

# Set thread count
java -jar target/benchmarks.jar -t 4

# Quick test (reduce iterations)
java -jar target/benchmarks.jar -wi 1 -i 3 -f 1
```

## Result Interpretation

### Typical Output Example
```
Benchmark                                    Mode  Cnt     Score     Error   Units
RecordVsStringKeyBenchmark.lookup_record_key  thrpt   10  1234.567 ± 12.345  ops/ms
RecordVsStringKeyBenchmark.lookup_string_key  thrpt   10  1100.123 ± 15.678  ops/ms
```

- **Mode**: Test mode (thrpt = throughput)
- **Cnt**: Number of measurements
- **Score**: Average score
- **Error**: Error range (95% confidence interval)
- **Units**: Units

### Performance Comparison Analysis
- Higher scores are better (throughput mode)
- Pay attention to error range; smaller errors indicate stable results
- Run multiple times to ensure result consistency
- Consider parameter settings for actual business scenarios

## Important Notes

1. **Environment Consistency**: Test under the same hardware and JVM version
2. **Statistical Significance**: Ensure sufficient iterations and fork count
3. **Business Relevance**: Test parameters should be close to actual usage scenarios
4. **Baseline Comparison**: Establish performance baselines and track performance trends
5. **Resource Isolation**: Avoid interference from other programs during testing

## JMH Use Cases and Examples

### 1. Data Structure Performance Comparison

**Scenario**: Choosing the optimal collection type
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

**Use Cases**:
- Compare ArrayList vs HashSet vs TreeSet lookup performance
- Performance under different data set sizes
- Choose appropriate data structures to optimize application performance

### 2. Algorithm Implementation Comparison

**Scenario**: Comparing different sorting algorithms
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

### 3. String Operation Optimization

**Scenario**: String concatenation performance comparison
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

### 4. Serialization Framework Comparison

**Scenario**: Choosing the best serialization solution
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

### 5. Cache Strategy Evaluation

**Scenario**: Performance of different cache implementations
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

### 6. Concurrent Performance Testing

**Scenario**: Performance comparison of thread-safe collections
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

### 7. JVM Parameter Tuning

**Scenario**: Testing the impact of different GC strategies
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
    // Same benchmark methods
}
```

### 8. Database Access Optimization

**Scenario**: Performance of different data access methods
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

### 9. Regular Expression Performance

**Scenario**: Compiled vs pre-compiled regular expressions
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

### 10. Memory Allocation Patterns

**Scenario**: Object pool vs direct creation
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
        sb.setLength(0); // Reset
        sb.append("Hello World");
        return sb;
    } finally {
        stringBuilderPool.returnObject(sb);
    }
}
```

## Real-world Application Scenarios

### Performance Regression Detection
```bash
# Establish performance baseline
java -jar target/benchmarks.jar -rf json -rff baseline.json

# Re-test after code changes
java -jar target/benchmarks.jar -rf json -rff current.json

# Compare results to detect performance regression
```

### A/B Testing Different Implementations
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

### Capacity Planning and Performance Prediction
```java
@Param({"1000", "10000", "100000", "1000000"})
public int dataSize;

@Benchmark
public void processData() {
    // Test performance under different data volumes
    // Used for predicting production environment performance
}
```

## Project Example: Record vs String Key Performance Comparison

### Project Overview

This project is a complete JMH benchmark example that compares the performance differences between Java Record and String as HashMap keys. Through systematic testing, it helps developers make better technical choices in real projects.

### Test Scenarios

The project tests performance across the following dimensions:

**Data Scale**:
- Small dataset: 10,000 records
- Medium dataset: 100,000 records  
- Large dataset: 1,000,000 records

**Cache Hit Rate**:
- 100% hit: Simulates hot data access
- 50% hit: Simulates mixed access patterns
- 0% hit: Simulates cold data or cache miss scenarios

**Test Metrics**:
- Throughput testing: Operations per millisecond (ops/ms)
- Overall performance of 1,000,000 lookup operations

### Runtime Environment Requirements

**Java Version**:
- JDK 17 or higher (project uses Record features)
- Oracle JDK or OpenJDK recommended

**Build Tool**:
- Apache Maven 3.6+ 
- Ensure Maven is properly configured with access to central repository

**System Requirements**:
- Memory: At least 4GB available memory (JVM configured with 2GB heap)
- CPU: Multi-core processor recommended (testing involves multiple forks)
- Operating System: Windows, macOS, Linux all supported

**Environment Check**:
```bash
# Check Java version
java -version

# Check Maven version  
mvn -version

# Check available memory
free -h  # Linux/macOS
# Or check in Windows Task Manager
```

### Quick Start

#### 1. Clone or Download Project
```bash
git clone <repository-url>
cd record-vs-string-key
```

#### 2. Compile Project
```bash
mvn clean compile
```

#### 3. Run Complete Benchmark
```bash
mvn clean package
java -jar target/benchmarks.jar
```

#### 4. Quick Test (Reduce Runtime)
```bash
# Quick verification (run only 1 iteration per parameter combination)
java -jar target/benchmarks.jar -wi 1 -i 1 -f 1

# Test specific scenario
java -jar target/benchmarks.jar -p size=10000 -p hitRate=1.0
```

### Custom Test Parameters

#### Modify Test Scale
Edit `src/main/java/bench/RecordVsStringKeyBenchmark.java`:

```java
// Modify dataset size
@Param({"1000", "10000", "50000"})  // Custom sizes
public int size;

// Modify lookup count
@Param({"100000", "500000"})        // Custom lookup count  
public int lookups;

// Modify hit rate
@Param({"0.8", "0.9", "1.0"})       // Custom hit rate
public double hitRate;
```

#### Adjust JVM Parameters
```java
@Fork(value = 1, jvmArgsAppend = {
    "-Xms4g", "-Xmx4g",           // Increase heap memory
    "-XX:+UseG1GC",               // Use G1 garbage collector
    "-XX:+PrintGCDetails"         // Print GC details
})
```

### Result Output and Analysis

#### Save Results to File
```bash
# Output JSON format results
java -jar target/benchmarks.jar -rf json -rff results.json

# Output CSV format results  
java -jar target/benchmarks.jar -rf csv -rff results.csv

# Verbose output mode
java -jar target/benchmarks.jar -v EXTRA
```

#### Result Interpretation Example
```
Benchmark                                     (hitRate)  (size)   Mode  Cnt  Score    Error   Units
RecordVsStringKeyBenchmark.lookup_record_key        1.0   10000  thrpt   10  0.210 ±  0.009  ops/ms
RecordVsStringKeyBenchmark.lookup_string_key        1.0   10000  thrpt   10  0.047 ±  0.003  ops/ms
```

**Key Metrics Explanation**:
- **Score**: Average throughput, higher values are better
- **Error**: 95% confidence interval, smaller values indicate more stable results  
- **Cnt**: Number of measurements, default 10 times
- **Mode**: thrpt indicates throughput mode

### Project Structure
```
record-vs-string-key/
├── pom.xml                           # Maven configuration file
├── README.md                         # Project documentation
├── src/
│   └── main/
│       └── java/
│           └── bench/
│               └── RecordVsStringKeyBenchmark.java  # Benchmark test class
└── target/
    └── benchmarks.jar               # Executable benchmark JAR
```

### Common Issues

**Q: OutOfMemoryError during execution**
A: Increase JVM heap memory: `-Xms4g -Xmx4g`

**Q: Test takes too long to run**  
A: Use fast mode: `-wi 1 -i 3 -f 1`

**Q: Want to test different JVM versions**
A: Use different JAVA_HOME to run tests

**Q: How to compare performance across code versions**
A: Establish baseline files, use version control to track performance changes

### Extended Experiments

Based on this project, you can further explore:

1. **Add other key types**: Test Integer, Long, custom classes, etc.
2. **Different Map implementations**: ConcurrentHashMap, LinkedHashMap, etc.  
3. **Memory usage analysis**: Use `-prof gc` to analyze garbage collection
4. **CPU hotspot analysis**: Use `-prof perf` or `-prof async` 

### Real-world Application Value

This type of comparison testing is particularly useful in the following scenarios:
- **Cache system design**: Choose optimal key types
- **High-frequency lookup optimization**: API response time optimization
- **Memory-sensitive applications**: Balance between performance and memory usage
- **Code refactoring decisions**: Quantify performance differences between implementation approaches

Through systematic benchmarking, you can avoid performance assumptions based on intuition and make data-driven technical decisions.