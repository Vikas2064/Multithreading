# Lock Fairness in Multithreading: A Comprehensive Guide

## Table of Contents
1. [Introduction](#introduction)
2. [What is Lock Fairness?](#what-is-lock-fairness)
3. [Fair vs Unfair Locks](#fair-vs-unfair-locks)
4. [Why Fairness Matters](#why-fairness-matters)
5. [Practical Examples](#practical-examples)
6. [Performance Implications](#performance-implications)
7. [Best Practices](#best-practices)

---

## Introduction

Lock fairness is a critical concept in multithreading that determines the order in which waiting threads acquire a lock. Understanding fairness is essential for building predictable, responsive, and starvation-free concurrent systems.

### Key Question
**When multiple threads are waiting for the same lock, which thread gets to execute next?**

This is where fairness comes into play.

---

## What is Lock Fairness?

Lock fairness refers to the **scheduling policy** used when multiple threads compete for a lock:

### Fair Lock (FIFO Ordering)
- **Definition**: Threads acquire locks in the **exact order they requested them**
- **Policy**: First-Come, First-Served (FIFO)
- **Guarantee**: No thread will be starved (always gets its turn)
- **Implementation**: Java's `ReentrantLock(true)`

### Unfair Lock (Barging)
- **Definition**: Threads **compete freely** for the lock; newer threads can jump ahead in the queue
- **Policy**: No guaranteed ordering
- **Risk**: Starvation (some threads might never get the lock)
- **Implementation**: Java's `ReentrantLock(false)` (default), `synchronized` keyword

---

## Fair vs Unfair Locks

### Visual Comparison

#### Unfair Lock (Default)
```
Queue of waiting threads: [Thread-1, Thread-2, Thread-3]

Lock is released...

WITHOUT fairness:
- Thread-0 (new arrival) immediately acquires lock (barges in!)
- Waiting threads [1, 2, 3] continue waiting

Result: Unpredictable ordering, potentially high latency for waiting threads
```

#### Fair Lock
```
Queue of waiting threads: [Thread-1, Thread-2, Thread-3]

Lock is released...

WITH fairness:
- Thread-1 acquires lock (first in queue)
- Thread-2 waits (next in queue)
- New arrivals must queue at the end

Result: Predictable FIFO ordering, low latency for all threads
```

### Code Comparison

```java
import java.util.concurrent.locks.ReentrantLock;

// UNFAIR LOCK (default)
private final ReentrantLock unfairLock = new ReentrantLock(false);
// OR
private final ReentrantLock unfairLock = new ReentrantLock();  // false is default

// FAIR LOCK
private final ReentrantLock fairLock = new ReentrantLock(true);

// Usage pattern is identical:
lock.lock();
try {
    // Critical section
} finally {
    lock.unlock();
}
```

---

## Why Fairness Matters

### 1. **Thread Starvation Prevention**
- **Unfair locks**: Some threads might wait indefinitely if new threads keep arriving
- **Fair locks**: Every thread gets its turn eventually

### 2. **Predictable Performance**
- **Unfair locks**: Unpredictable latency for waiting threads
- **Fair locks**: Consistent, predictable wait times

### 3. **Response Time Guarantees**
- **Unfair locks**: Some critical operations might be delayed indefinitely
- **Fair locks**: Upper bound on wait time

### 4. **System Fairness**
- **Unfair locks**: High-frequency threads monopolize the lock
- **Fair locks**: All threads get equal opportunity

---

## Practical Examples

### Example 1: Basic Fair vs Unfair Lock Comparison

```java
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.List;

public class FairnessComparison {
    
    // Unfair Lock Example
    static class UnfairLockExample {
        private final ReentrantLock unfairLock = new ReentrantLock(false);
        private long[] waitTimes = new long[10];
        private int counter = 0;
        
        public void accessResource(int threadId) {
            long startTime = System.nanoTime();
            unfairLock.lock();
            try {
                long waitTime = System.nanoTime() - startTime;
                waitTimes[threadId] = TimeUnit.NANOSECONDS.toMillis(waitTime);
                
                // Simulate work
                Thread.sleep(10);
                System.out.println("Thread-" + threadId + " executed (unfair lock)");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                unfairLock.unlock();
            }
        }
        
        public long[] getWaitTimes() {
            return waitTimes;
        }
    }
    
    // Fair Lock Example
    static class FairLockExample {
        private final ReentrantLock fairLock = new ReentrantLock(true);
        private long[] waitTimes = new long[10];
        
        public void accessResource(int threadId) {
            long startTime = System.nanoTime();
            fairLock.lock();
            try {
                long waitTime = System.nanoTime() - startTime;
                waitTimes[threadId] = TimeUnit.NANOSECONDS.toMillis(waitTime);
                
                // Simulate work
                Thread.sleep(10);
                System.out.println("Thread-" + threadId + " executed (fair lock)");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                fairLock.unlock();
            }
        }
        
        public long[] getWaitTimes() {
            return waitTimes;
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== UNFAIR LOCK COMPARISON ===");
        testUnfairLock();
        
        System.out.println("\n=== FAIR LOCK COMPARISON ===");
        testFairLock();
    }
    
    private static void testUnfairLock() throws InterruptedException {
        UnfairLockExample unfairExample = new UnfairLockExample();
        CountDownLatch latch = new CountDownLatch(10);
        
        for (int i = 0; i < 10; i++) {
            final int threadId = i;
            new Thread(() -> {
                unfairExample.accessResource(threadId);
                latch.countDown();
            }, "Unfair-Thread-" + i).start();
        }
        
        latch.await();
        
        long[] waitTimes = unfairExample.getWaitTimes();
        long avgWait = 0;
        long maxWait = 0;
        for (long time : waitTimes) {
            avgWait += time;
            maxWait = Math.max(maxWait, time);
        }
        System.out.println("Unfair Lock - Avg Wait: " + (avgWait / 10) + "ms, Max Wait: " + maxWait + "ms");
    }
    
    private static void testFairLock() throws InterruptedException {
        FairLockExample fairExample = new FairLockExample();
        CountDownLatch latch = new CountDownLatch(10);
        
        for (int i = 0; i < 10; i++) {
            final int threadId = i;
            new Thread(() -> {
                fairExample.accessResource(threadId);
                latch.countDown();
            }, "Fair-Thread-" + i).start();
        }
        
        latch.await();
        
        long[] waitTimes = fairExample.getWaitTimes();
        long avgWait = 0;
        long maxWait = 0;
        for (long time : waitTimes) {
            avgWait += time;
            maxWait = Math.max(maxWait, time);
        }
        System.out.println("Fair Lock - Avg Wait: " + (avgWait / 10) + "ms, Max Wait: " + maxWait + "ms");
    }
}
```

**Expected Output Pattern**:
- **Unfair Lock**: Highly variable wait times, some threads might have very short wait times (barging), others long
- **Fair Lock**: More consistent wait times, all threads wait approximately the same duration

---

### Example 2: Thread Starvation with Unfair Locks

```java
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.atomic.AtomicInteger;

public class StarvationExample {
    
    static class UnfairLockStarvation {
        private final ReentrantLock lock = new ReentrantLock(false);  // Unfair
        private final AtomicInteger executionCount = new AtomicInteger(0);
        
        public void criticalSection(String threadName) {
            lock.lock();
            try {
                int count = executionCount.incrementAndGet();
                System.out.println(threadName + " executed (total: " + count + ")");
                Thread.sleep(5);  // Simulate work
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.unlock();
            }
        }
    }
    
    static class FairLockNoStarvation {
        private final ReentrantLock lock = new ReentrantLock(true);  // Fair
        private final AtomicInteger executionCount = new AtomicInteger(0);
        
        public void criticalSection(String threadName) {
            lock.lock();
            try {
                int count = executionCount.incrementAndGet();
                System.out.println(threadName + " executed (total: " + count + ")");
                Thread.sleep(5);  // Simulate work
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.unlock();
            }
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== UNFAIR LOCK - STARVATION RISK ===");
        demonstrateUnfairStarvation();
        
        System.out.println("\n=== FAIR LOCK - NO STARVATION ===");
        demonstrateFairNoStarvation();
    }
    
    private static void demonstrateUnfairStarvation() throws InterruptedException {
        UnfairLockStarvation example = new UnfairLockStarvation();
        Thread[] threads = new Thread[5];
        
        for (int i = 0; i < 5; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 20; j++) {
                    example.criticalSection("Unfair-Thread-" + id);
                    try {
                        Thread.sleep(1);  // Small delay between requests
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            threads[i].start();
        }
        
        for (Thread t : threads) {
            t.join();
        }
    }
    
    private static void demonstrateFairNoStarvation() throws InterruptedException {
        FairLockNoStarvation example = new FairLockNoStarvation();
        Thread[] threads = new Thread[5];
        
        for (int i = 0; i < 5; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 20; j++) {
                    example.criticalSection("Fair-Thread-" + id);
                    try {
                        Thread.sleep(1);  // Small delay between requests
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            threads[i].start();
        }
        
        for (Thread t : threads) {
            t.join();
        }
    }
}
```

---

### Example 3: Real-World Scenario - Bank Teller Queue

```java
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.Random;

public class BankTellerQueue {
    
    static class BankAccount {
        private final double initialBalance = 1000;
        private double balance = initialBalance;
        private final ReentrantLock lock;
        private final String accountType;
        
        // Constructor with fairness option
        public BankAccount(boolean fair, String accountType) {
            this.lock = new ReentrantLock(fair);
            this.accountType = accountType;
        }
        
        public void withdraw(double amount, String customerName) {
            long startWait = System.currentTimeMillis();
            lock.lock();
            try {
                long waitTime = System.currentTimeMillis() - startWait;
                
                if (balance >= amount) {
                    // Simulate processing time
                    Thread.sleep(new Random().nextInt(50) + 10);
                    balance -= amount;
                    System.out.printf("%s account - %s withdrew $%.2f (waited %dms)%n", 
                        accountType, customerName, amount, waitTime);
                } else {
                    System.out.printf("%s account - %s: Insufficient funds (waited %dms)%n", 
                        accountType, customerName, waitTime);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.unlock();
            }
        }
        
        public double getBalance() {
            lock.lock();
            try {
                return balance;
            } finally {
                lock.unlock();
            }
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== UNFAIR BANK (Potential Long Waits) ===");
        demonstrateUnfairBank();
        
        System.out.println("\n=== FAIR BANK (Consistent Service) ===");
        demonstrateFairBank();
    }
    
    private static void demonstrateUnfairBank() throws InterruptedException {
        BankAccount unfairAccount = new BankAccount(false, "UNFAIR");
        CountDownLatch latch = new CountDownLatch(10);
        
        for (int i = 0; i < 10; i++) {
            final int customerId = i;
            new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    unfairAccount.withdraw(50 + new Random().nextInt(100), "Customer-" + customerId);
                    try {
                        Thread.sleep(new Random().nextInt(10));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                latch.countDown();
            }).start();
        }
        
        latch.await();
        System.out.println("Final balance: $" + unfairAccount.getBalance());
    }
    
    private static void demonstrateFairBank() throws InterruptedException {
        BankAccount fairAccount = new BankAccount(true, "FAIR");
        CountDownLatch latch = new CountDownLatch(10);
        
        for (int i = 0; i < 10; i++) {
            final int customerId = i;
            new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    fairAccount.withdraw(50 + new Random().nextInt(100), "Customer-" + customerId);
                    try {
                        Thread.sleep(new Random().nextInt(10));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                latch.countDown();
            }).start();
        }
        
        latch.await();
        System.out.println("Final balance: $" + fairAccount.getBalance());
    }
}
```

---

### Example 4: Intrinsic Locks vs ReentrantLock Fairness

```java
import java.util.concurrent.locks.ReentrantLock;

public class IntrinsicVsReentrantFairness {
    
    // INTRINSIC LOCK (synchronized) - UNFAIR ONLY
    static class IntrinsicLockExample {
        private int counter = 0;
        
        public synchronized void increment(String threadName) {
            long start = System.nanoTime();
            try {
                Thread.sleep(5);
                counter++;
                long elapsed = (System.nanoTime() - start) / 1_000_000;
                System.out.println(threadName + " - Intrinsic (unfair) - Counter: " + counter);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        public synchronized int getCounter() {
            return counter;
        }
    }
    
    // REENTRANT LOCK - CAN BE FAIR
    static class ReentrantFairExample {
        private int counter = 0;
        private final ReentrantLock fairLock = new ReentrantLock(true);
        
        public void increment(String threadName) {
            long start = System.nanoTime();
            fairLock.lock();
            try {
                Thread.sleep(5);
                counter++;
                long elapsed = (System.nanoTime() - start) / 1_000_000;
                System.out.println(threadName + " - ReentrantLock (fair) - Counter: " + counter);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                fairLock.unlock();
            }
        }
        
        public int getCounter() {
            fairLock.lock();
            try {
                return counter;
            } finally {
                fairLock.unlock();
            }
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== INTRINSIC LOCK (synchronized) - Always Unfair ===");
        testIntrinsicLock();
        
        System.out.println("\n=== REENTRANT LOCK - Configurable Fairness ===");
        testReentrantFairLock();
    }
    
    private static void testIntrinsicLock() throws InterruptedException {
        IntrinsicLockExample example = new IntrinsicLockExample();
        Thread[] threads = new Thread[5];
        
        for (int i = 0; i < 5; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 3; j++) {
                    example.increment("Thread-" + id);
                }
            });
            threads[i].start();
        }
        
        for (Thread t : threads) {
            t.join();
        }
    }
    
    private static void testReentrantFairLock() throws InterruptedException {
        ReentrantFairExample example = new ReentrantFairExample();
        Thread[] threads = new Thread[5];
        
        for (int i = 0; i < 5; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 3; j++) {
                    example.increment("Thread-" + id);
                }
            });
            threads[i].start();
        }
        
        for (Thread t : threads) {
            t.join();
        }
    }
}
```

**Key Insight**: 
- `synchronized` keyword has **no fairness option** - always unfair
- Only `ReentrantLock` allows configurable fairness

---

## Performance Implications

### Fairness Has Overhead

```java
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.TimeUnit;

public class FairnessPerformanceImpact {
    
    static class PerformanceTest {
        private final ReentrantLock lock;
        private int counter = 0;
        
        public PerformanceTest(boolean fair) {
            this.lock = new ReentrantLock(fair);
        }
        
        public void increment() {
            lock.lock();
            try {
                counter++;
            } finally {
                lock.unlock();
            }
        }
        
        public int getCounter() {
            return counter;
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== PERFORMANCE COMPARISON ===");
        
        // Unfair lock performance
        long unfairTime = measurePerformance(false);
        
        // Fair lock performance
        long fairTime = measurePerformance(true);
        
        System.out.println("\nUnfair Lock Time: " + unfairTime + "ms");
        System.out.println("Fair Lock Time:   " + fairTime + "ms");
        System.out.println("Overhead: " + ((double)(fairTime - unfairTime) / unfairTime * 100) + "%");
    }
    
    private static long measurePerformance(boolean fair) throws InterruptedException {
        PerformanceTest test = new PerformanceTest(fair);
        int numThreads = 10;
        long iterations = 100_000;
        
        long startTime = System.currentTimeMillis();
        
        Thread[] threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) {
            threads[i] = new Thread(() -> {
                for (long j = 0; j < iterations; j++) {
                    test.increment();
                }
            });
            threads[i].start();
        }
        
        for (Thread t : threads) {
            t.join();
        }
        
        return System.currentTimeMillis() - startTime;
    }
}
```

### Performance Trade-off Table

| Aspect | Unfair Lock | Fair Lock |
|--------|------------|-----------|
| **Throughput** | Higher | Lower (10-20% overhead) |
| **Latency (avg)** | Lower | Higher |
| **Latency (max)** | Much higher | Consistent |
| **CPU Cache Efficiency** | Better | Worse (FIFO has overhead) |
| **Thread Starvation** | Possible | Impossible |
| **Predictability** | Unpredictable | Predictable |

### When to Use Fair Locks

✅ **Use Fair Locks When:**
- Response time guarantees are critical
- You need to prevent thread starvation
- Throughput can sacrifice 10-20% for fairness
- Interactive/responsive systems (UI threads, web servers)

❌ **Use Unfair Locks When:**
- Throughput is the primary concern
- Starvation risk is low (not all threads compete equally)
- Latency is less important than throughput
- High-performance batch processing

---

## Best Practices

### 1. Default to Unfair (or synchronized) for Performance

```java
// GOOD - Use default unfair lock for better performance
private final ReentrantLock lock = new ReentrantLock();

lock.lock();
try {
    // Critical section
} finally {
    lock.unlock();
}
```

### 2. Use Fair Lock Only When Necessary

```java
// GOOD - Fair lock when response time guarantees matter
private final ReentrantLock fairLock = new ReentrantLock(true);

fairLock.lock();
try {
    // Critical section with guaranteed wait order
} finally {
    fairLock.unlock();
}
```

### 3. Document Lock Fairness Policy

```java
public class BankService {
    // FAIRNESS POLICY: Using fair locks to ensure all customers
    // get served in order (prevent some customers from starving)
    private final ReentrantLock accountLock = new ReentrantLock(true);
    
    public void processTransaction() {
        accountLock.lock();
        try {
            // Process transaction
        } finally {
            accountLock.unlock();
        }
    }
}
```

### 4. Consider Avoiding Shared Locks Under High Contention

```java
// PROBLEM - High contention with fair lock = poor performance
public class HighContentionScenario {
    private final ReentrantLock fairLock = new ReentrantLock(true);
    private int counter = 0;
    
    public void increment() {
        fairLock.lock();  // Fair lock overhead is significant here
        try {
            counter++;
        } finally {
            fairLock.unlock();
        }
    }
}

// SOLUTION - Consider lock-free alternatives
public class ImprovedHighContentionScenario {
    private final AtomicInteger counter = new AtomicInteger(0);
    
    public void increment() {
        counter.incrementAndGet();  // Lock-free, much faster
    }
}
```

### 5. Use Timeout with Fair Locks

```java
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class FairLockWithTimeout {
    private final ReentrantLock fairLock = new ReentrantLock(true);
    
    public boolean tryOperation(long timeoutMs) {
        try {
            if (fairLock.tryLock(timeoutMs, TimeUnit.MILLISECONDS)) {
                try {
                    // Critical section
                    return true;
                } finally {
                    fairLock.unlock();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;  // Timeout occurred
    }
}
```

---

## Key Takeaways

### Summary

1. **Lock Fairness** = Order of thread execution when multiple threads compete for a lock

2. **Fair Lock (FIFO)**:
   - Guarantees FIFO ordering
   - Prevents starvation
   - Higher latency/lower throughput
   - 10-20% performance overhead

3. **Unfair Lock (Barging)**:
   - No guaranteed ordering
   - Better throughput
   - Risk of starvation
   - Default behavior

4. **In Java**:
   - `synchronized` = Always unfair (no option)
   - `ReentrantLock(true)` = Fair
   - `ReentrantLock(false)` = Unfair (default)

5. **Choose Based On**:
   - Performance critical? → Use unfair (default)
   - Need guarantees? → Use fair
   - Lock contention low? → Use unfair (overhead not worth it)
   - Interactive system? → Consider fair

### Decision Flow Chart

```
Do you need to prevent thread starvation?
├─ Yes, absolutely critical → ReentrantLock(true) - Fair
├─ No, performance matters → ReentrantLock(false) - Unfair
└─ Unsure? → Start with unfair (default) for better performance
```

---

## Related Concepts

- **Lock Starvation**: Situation where a thread never gets the lock (prevented by fair locks)
- **Lock Contention**: When many threads compete for same lock (fair locks help here)
- **Deadlock**: When threads wait indefinitely for each other (orthogonal to fairness)
- **Lock Coarsening**: Combining multiple locks into one (can worsen fairness issues)
- **Lock Granularity**: How fine-grained your locks are (affects fairness perception)

---

## Conclusion

Lock fairness is not about being "nice to threads" — it's about **building predictable, responsive systems that don't starve threads**. While unfair locks generally offer better throughput, fair locks provide the essential guarantee that every thread will eventually get its turn. Choose based on your system's requirements: maximize throughput or maximize responsiveness.

For most applications, the default unfair lock is sufficient. But when building interactive systems, services with SLA guarantees, or any system where thread responsiveness matters, fair locks are worth the performance trade-off.

