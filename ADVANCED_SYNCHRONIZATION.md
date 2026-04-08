# Advanced Synchronization Concepts & Deadlock

## Table of Contents
1. [Happens-Before Relationship](#happens-before-relationship)
2. [Memory Visibility](#memory-visibility)
3. [Deadlock - The Major Problem](#deadlock---the-major-problem)
4. [Condition Variables](#condition-variables)
5. [Semaphores](#semaphores)
6. [Barrier Pattern](#barrier-pattern)

---

## Happens-Before Relationship

### What is "Happens-Before"?

In multithreading, **"happens-before"** is a guarantee that one action's effects will be visible to another action.

Without explicit synchronization or volatile, there's **no guarantee** about visibility between threads!

### Happens-Before Rules

```
┌─────────────────────────────────────────┐
│      Happens-Before Relationships      │
└─────────────────────────────────────────┘

1. THREAD START RULE
   Thread t = new Thread(runnable);
   t.start();
   ↓
   Everything in the thread's run() can see
   changes made before start()

2. THREAD TERMINATION RULE
   t.join();
   ↓
   Everything in thread t happens-before
   the join() returns

3. SYNCHRONIZATION LOCK RULE
   synchronized(obj) {
       action1;
   }
   // Later...
   synchronized(obj) {
       action2;
   }
   ↓
   action1 happens-before action2

4. VOLATILE WRITE RULE
   volatile int x = value;
   ↓
   All subsequent volatile reads see
   the change

5. THREAD INTERRUPTION RULE
   thread.interrupt();
   ↓
   Happens-before the catch of
   InterruptedException
```

### Example: Happens-Before

```java
public class HappensBeforeExample {
    int x = 0;
    boolean flag = false;
    
    public void thread1() {
        x = 1;              // Action A
        flag = true;        // Action B
        // Action B happens-before any write to flag in other threads
    }
    
    public void thread2() {
        while (!flag) {}    // Spin wait
        System.out.println(x);  // ✓ GUARANTEED to print 1
                                // (not 0) because:
                                // flagWrite happens-before flag read in while loop
    }
}
```

### Without Synchronization (BAD)

```java
public class NoSynchronization {
    int x = 0;
    boolean flag = false;
    
    public void thread1() {
        x = 1;
        flag = true;  // ❌ NOT volatile - no happens-before!
    }
    
    public void thread2() {
        while (!flag) {}
        System.out.println(x);  // ❌ Could print 0 or 1 (unpredictable)
                                // No guarantee that x=1 is visible
    }
}
```

---

## Memory Visibility

### The Problem: CPU Caches

Modern CPUs have multiple levels of caches:

```
┌─────────────────────────────────────────────────────┐
│                  Shared Main Memory                 │
│                    (sharedVar=0)                    │
└──────────────────┬──────────────────────────────────┘
                   │
         ┌─────────┴─────────┐
         │                   │
    ┌────▼─────┐        ┌────▼─────┐
    │ CPU 1    │        │ CPU 2    │
    │ Cache    │        │ Cache    │
    │(var=0)   │        │(var=0)   │
    └──────────┘        └──────────┘
         │                   │
    Thread 1            Thread 2
```

### Scenario: Cache Incoherence

```java
public class CacheIncoherence {
    int value = 0;  // ❌ NOT volatile
    
    public void writer() {
        value = 42;
        // This might only be written to Thread 1's cache
        // Not yet flushed to main memory!
    }
    
    public void reader() {
        int temp = value;
        System.out.println(temp);  
        // ❌ Might read 0 from its own cache
        // Not the updated 42 from main memory!
    }
}
```

### Solution: Volatile (Forces Main Memory)

```java
public class WithVolatile {
    volatile int value = 0;  // ✅ Forces main memory access
    
    public void writer() {
        value = 42;
        // ✅ Immediately written to main memory
        // Caches of other threads are invalidated
    }
    
    public void reader() {
        int temp = value;  
        // ✅ Always reads from main memory
        // Gets the latest value
        System.out.println(temp);  // Prints 42
    }
}
```

---

## Deadlock - The Major Problem

### What is Deadlock?

**Deadlock** occurs when threads are waiting for each other to release resources, creating a circular wait. All threads get stuck forever!

### Classic Deadlock Scenario

```
Thread 1                          Thread 2
    │                               │
    ├─ Acquire Lock A               │
    │                            ├─ Acquire Lock B
    │                               │
    ├─ Try to Acquire Lock B     ├─ Try to Acquire Lock A
    │   (BLOCKED - held by Th2)  │   (BLOCKED - held by Th1)
    │                               │
    └─ DEADLOCK - waiting forever ──┘
```

### Deadlock Code Example

```java
public class DeadlockExample {
    private Object lock1 = new Object();
    private Object lock2 = new Object();
    
    public void thread1Method() {
        synchronized(lock1) {
            System.out.println("Thread 1: Has lock1");
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            
            // Try to get lock2 (which thread 2 might have)
            synchronized(lock2) {
                System.out.println("Thread 1: Got lock2 too");
            }
        }
    }
    
    public void thread2Method() {
        synchronized(lock2) {  // Acquire in DIFFERENT order
            System.out.println("Thread 2: Has lock2");
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            
            // Try to get lock1 (which thread 1 has)
            synchronized(lock1) {
                System.out.println("Thread 2: Got lock1 too");
            }
        }
    }
    
    public static void main(String[] args) {
        DeadlockExample example = new DeadlockExample();
        
        Thread t1 = new Thread(example::thread1Method);
        Thread t2 = new Thread(example::thread2Method);
        
        t1.start();
        t2.start();
        
        // ❌ Both threads will hang indefinitely!
        // DEADLOCK!
    }
}
```

### Conditions for Deadlock (All 4 Must Be Present)

```
1. MUTUAL EXCLUSION
   Resources cannot be shared
   (locks are exclusive)

2. HOLD AND WAIT
   Thread holds a resource while waiting
   for another resource

3. NO PREEMPTION
   Resources cannot be forcibly taken away
   (can't force a lock release)

4. CIRCULAR WAIT
   Thread A → Resource B → Thread C → Resource A
   (circular chain of resource dependencies)
```

### Deadlock Prevention Strategies

#### Strategy 1: Lock Ordering (Always acquire locks in same order)

```java
public class NoDeadlockWithOrdering {
    private Object lock1 = new Object();
    private Object lock2 = new Object();
    
    // ✅ ALWAYS acquire lock1 first, then lock2
    public void thread1Method() {
        synchronized(lock1) {
            synchronized(lock2) {
                // Critical section
            }
        }
    }
    
    // ✅ SAME ORDER - lock1 first, then lock2
    public void thread2Method() {
        synchronized(lock1) {  // Same order!
            synchronized(lock2) {
                // Critical section
            }
        }
    }
}
```

#### Strategy 2: Timeout with ReentrantLock

```java
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.TimeUnit;

public class NoDeadlockWithTimeout {
    private ReentrantLock lock1 = new ReentrantLock();
    private ReentrantLock lock2 = new ReentrantLock();
    
    public void thread1Method() {
        try {
            if (lock1.tryLock(1, TimeUnit.SECONDS)) {
                try {
                    if (lock2.tryLock(1, TimeUnit.SECONDS)) {
                        try {
                            // Critical section
                        } finally {
                            lock2.unlock();
                        }
                    } else {
                        System.out.println("Couldn't get lock2 - backing off");
                    }
                } finally {
                    lock1.unlock();
                }
            } else {
                System.out.println("Couldn't get lock1 - backing off");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    // If one thread can't get locks, it backs off and retries
    // ✓ No deadlock!
}
```

#### Strategy 3: Use Higher-Level Constructs

```java
import java.util.concurrent.Semaphore;

public class NoDeadlockWithSemaphore {
    // Using semaphores instead of nested locks
    private Semaphore semaphore = new Semaphore(1);
    
    public void criticalSection() {
        try {
            semaphore.acquire();
            try {
                // Single lock - no deadlock possible
            } finally {
                semaphore.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

### Detecting Deadlock

```java
public class DeadlockDetector {
    public static void main(String[] args) throws Exception {
        // Run your potentially deadlocking code
        
        // Check if threads are deadlocked
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long[] threadIds = bean.findDeadlockedThreads();
        
        if (threadIds != null) {
            System.out.println("❌ DEADLOCK DETECTED!");
            ThreadInfo[] threadInfos = bean.getThreadInfo(threadIds);
            
            for (ThreadInfo info : threadInfos) {
                System.out.println("Thread: " + info.getThreadName());
                System.out.println("  Blocked on: " + info.getLockName());
                System.out.println("  Owned by thread: " + info.getLockOwnerId());
            }
        } else {
            System.out.println("✓ No deadlock detected");
        }
    }
}
```

---

## Condition Variables

### Problem: Busy Waiting

```java
public class BusyWaitExample {
    private boolean ready = false;
    
    public void waitForReady() {
        while (!ready) {
            // ❌ Wasteful! Thread consumes CPU cycles doing nothing
            // Busy waiting / spinning
        }
        System.out.println("Ready!");
    }
    
    public void setReady() {
        ready = true;
    }
}
```

### Solution: Condition Variables

With `ReentrantLock` and `Condition`:

```java
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Condition;

public class ConditionVariableExample {
    private ReentrantLock lock = new ReentrantLock();
    private Condition readyCondition = lock.newCondition();
    private boolean ready = false;
    
    public void waitForReady() throws InterruptedException {
        lock.lock();
        try {
            // ✅ Efficiently wait - thread is suspended (no CPU waste)
            while (!ready) {
                readyCondition.await();  // Release lock and sleep
            }
            System.out.println("Ready!");
        } finally {
            lock.unlock();
        }
    }
    
    public void setReady() {
        lock.lock();
        try {
            ready = true;
            readyCondition.signalAll();  // Wake up all waiting threads
        } finally {
            lock.unlock();
        }
    }
}
```

### Synchronized Variant with wait/notify

```java
public class SynchronizedWaitNotify {
    private boolean ready = false;
    
    public synchronized void waitForReady() throws InterruptedException {
        while (!ready) {
            this.wait();  // Release lock and wait
        }
        System.out.println("Ready!");
    }
    
    public synchronized void setReady() {
        ready = true;
        this.notifyAll();  // Wake up all waiting threads
    }
}
```

---

## Semaphores

### Semaphore: A Counter-Based Lock

A **semaphore** maintains a counter of available resources:

```java
import java.util.concurrent.Semaphore;

public class SemaphoreExample {
    // Create a semaphore with 3 permits (max 3 threads)
    private Semaphore semaphore = new Semaphore(3);
    
    public void accessLimitedResource() {
        try {
            semaphore.acquire();  // Wait if counter is 0
            try {
                System.out.println(Thread.currentThread().getName() + " accessing resource");
                Thread.sleep(1000);
                System.out.println(Thread.currentThread().getName() + " done");
            } finally {
                semaphore.release();  // Increment counter
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

### Use Case: Rate Limiting

```java
public class RateLimiter {
    private Semaphore semaphore;
    
    public RateLimiter(int requestsPerSecond) {
        this.semaphore = new Semaphore(requestsPerSecond);
        
        // Refill permits every second
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                    semaphore.release(requestsPerSecond);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }).start();
    }
    
    public void acquireToken() throws InterruptedException {
        semaphore.acquire();
    }
}
```

---

## Barrier Pattern

### CyclicBarrier: Wait for N Threads

```java
import java.util.concurrent.CyclicBarrier;

public class BarrierExample {
    public static void main(String[] args) throws Exception {
        int numThreads = 5;
        CyclicBarrier barrier = new CyclicBarrier(numThreads, () -> {
            System.out.println(">>> All threads reached barrier! Starting phase 2...");
        });
        
        for (int i = 0; i < numThreads; i++) {
            final int id = i;
            new Thread(() -> {
                try {
                    System.out.println("Thread-" + id + " starting phase 1");
                    Thread.sleep((id + 1) * 1000);  // Simulate different completion times
                    
                    System.out.println("Thread-" + id + " waiting at barrier...");
                    barrier.await();  // Block until all threads reach here
                    
                    System.out.println("Thread-" + id + " starting phase 2");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }
    }
}
```

### Output:
```
Thread-0 starting phase 1
Thread-1 starting phase 1
Thread-2 starting phase 1
Thread-3 starting phase 1
Thread-4 starting phase 1
Thread-0 waiting at barrier...
Thread-1 waiting at barrier...
Thread-2 waiting at barrier...
Thread-3 waiting at barrier...
Thread-4 waiting at barrier...
>>> All threads reached barrier! Starting phase 2...
Thread-4 starting phase 2
Thread-3 starting phase 2
...
```

---

## Summary Table: Advanced Synchronization

| Mechanism | Purpose | Use Case |
|-----------|---------|----------|
| **Happens-Before** | Memory visibility guarantees | Understanding synchronization semantics |
| **Volatile** | Cache visibility | Simple flag variables |
| **Lock Ordering** | Deadlock prevention | Multiple locks pattern |
| **tryLock with timeout** | Deadlock avoidance | Graceful failure on timeout |
| **Condition Variable** | Efficient waiting | Producer-consumer, thread coordination |
| **wait/notify** | Synchronized version of condition | Object-level signaling |
| **Semaphore** | Counting resource access | Rate limiting, pool management |
| **CyclicBarrier** | Multi-phase synchronization | Coordinated phase execution |

---

## Key Takeaways

✅ **Happens-Before** ensures memory visibility

✅ **Volatile** solves cache visibility issues for simple cases

✅ **Deadlock** requires all 4 conditions - prevent at least one

✅ **Lock ordering** is simplest deadlock prevention

✅ **Condition variables** are better than busy waiting

✅ **Semaphores** are great for resource pools and rate limiting

✅ **Barriers** synchronize multiple threads at checkpoints


