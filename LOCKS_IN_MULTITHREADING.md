# Locks in Multithreading: A Comprehensive Guide

## Table of Contents
1. [Fundamentals](#fundamentals)
2. [Types of Locks](#types-of-locks)
3. [Synchronized Methods](#synchronized-methods)
4. [Synchronized Blocks](#synchronized-blocks)
5. [ReentrantLock](#reentrantlock)
6. [Volatile](#volatile)
7. [Atomic Variables](#atomic-variables)
8. [Concurrent Collections](#concurrent-collections)
9. [Lock Comparisons](#lock-comparisons)
10. [Best Practices](#best-practices)

---

## Fundamentals

### What is a Lock?
A lock is a synchronization mechanism that ensures only one thread can access a shared resource at a time. Locks prevent **race conditions** where multiple threads modify data simultaneously, causing unpredictable results.

### Why Do We Need Locks?
- **Race Conditions**: When multiple threads access and modify shared data without coordination
- **Data Inconsistency**: Thread A reads value, Thread B modifies it, Thread A uses outdated value
- **Visibility Issues**: Changes made by one thread may not be visible to another thread

### Key Concepts
- **Critical Section**: Block of code that accesses shared resources
- **Mutual Exclusion**: Only one thread executes the critical section at a time
- **Atomicity**: Operation completes without interruption
- **Visibility**: Changes are visible to other threads immediately

---

## Types of Locks

Locks can be classified in multiple ways:

### 1. Classification by Lock Mechanism

#### A. Intrinsic Locks (Monitor Locks)
**Definition**: Built-in locks associated with every Java object.

```java
public synchronized void method() {
    // Uses intrinsic lock on 'this' object
}

synchronized(object) {
    // Uses intrinsic lock on 'object'
}
```

**Characteristics**:
- Every Java object has an intrinsic lock
- Automatically acquired and released
- Cannot be interrupted
- No timeout support
- Simple to use

**When to Use**: Simple synchronization, low contention, prefer simplicity

---

#### B. Explicit Locks (Programmatic Locks)
**Definition**: Locks that are explicitly created and managed by the programmer.

```java
private final ReentrantLock lock = new ReentrantLock();

lock.lock();
try {
    // Critical section
} finally {
    lock.unlock();
}
```

**Characteristics**:
- Manually created and managed
- Offers advanced features (timeout, interruption, fairness)
- More flexible than intrinsic locks
- Higher complexity

**When to Use**: Need advanced features, high-contention scenarios, explicit control needed

---

### 2. Classification by Behavior

#### A. Binary Locks (Mutex)
**Definition**: A lock that can be in one of two states: locked or unlocked.

```java
// Intrinsic locks and ReentrantLock without fair mode act as binary locks
private final ReentrantLock binaryLock = new ReentrantLock(false);  // Binary behavior

binaryLock.lock();
try {
    // Only one thread at a time
} finally {
    binaryLock.unlock();
}
```

**Characteristics**:
- Only locked or unlocked (no intermediate states)
- Thread either acquires lock or blocks/queues
- Used for mutual exclusion
- Simplest lock type

---

#### B. Semaphores
**Definition**: A counting lock that allows N threads to access a resource simultaneously.

```java
import java.util.concurrent.Semaphore;

private final Semaphore semaphore = new Semaphore(3);  // 3 permits

public void accessResource() throws InterruptedException {
    semaphore.acquire();  // Decreases permit count
    try {
        // Up to 3 threads can execute here simultaneously
    } finally {
        semaphore.release();  // Increases permit count
    }
}
```

**Use Cases**: Connection pools (limit concurrent connections), resource throttling

---

#### C. Read-Write Locks
**Definition**: Allows multiple readers OR one writer, but not both simultaneously.

```java
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

private final ReadWriteLock rwLock = new ReentrantReadWriteLock();

public void readData() {
    rwLock.readLock().lock();
    try {
        // Multiple threads can read simultaneously
    } finally {
        rwLock.readLock().unlock();
    }
}

public void writeData() {
    rwLock.writeLock().lock();
    try {
        // Exclusive access - no readers allowed
    } finally {
        rwLock.writeLock().unlock();
    }
}
```

**Benefits**: Better concurrency for read-heavy workloads
**Trade-off**: More complex, higher overhead than simple mutex

---

### 3. Classification by Acquisition Strategy

#### A. Blocking Locks (Pessimistic Locking)
**Definition**: Thread blocks/waits until lock is available.

```java
private final Object lock = new Object();

synchronized(lock) {
    // Thread waits here if lock is held by another thread
}

// Or with ReentrantLock
private final ReentrantLock lock = new ReentrantLock();
lock.lock();  // Blocks until lock acquired
try {
    // Critical section
} finally {
    lock.unlock();
}
```

**Characteristics**:
- Thread becomes blocked/waiting
- Context switch overhead
- Suitable for high contention
- Can lead to deadlock

---

#### B. Non-Blocking Locks (Optimistic Locking)
**Definition**: Thread doesn't wait; instead uses retry mechanism (CAS - Compare And Swap).

```java
import java.util.concurrent.atomic.AtomicInteger;

private final AtomicInteger counter = new AtomicInteger(0);

public void increment() {
    int oldValue, newValue;
    do {
        oldValue = counter.get();
        newValue = oldValue + 1;
    } while (!counter.compareAndSet(oldValue, newValue));  // Retry if failed
}
```

**Characteristics**:
- No blocking, uses retry/spin
- Better performance under low contention
- No deadlock risk
- Busy waiting in extreme cases

**When to Use**: Low contention, simple operations, performance critical

---

#### C. Spin Locks
**Definition**: Thread spins in a loop waiting for lock instead of blocking.

```java
public class SpinLock {
    private volatile boolean locked = false;
    
    public void lock() {
        while (true) {
            if (!locked) {
                locked = true;
                return;  // Acquired lock
            }
            // Spin (busy wait) - wastes CPU cycles
        }
    }
    
    public void unlock() {
        locked = false;
    }
}
```

**Characteristics**:
- Thread continuously checks lock status
- Wastes CPU cycles
- Useful for very short critical sections
- Poor performance on single-core systems

**When NOT to Use**: Generally avoid in production; use JVM optimized locks instead

---

### 4. Classification by Fairness

#### A. Fair Locks (FIFO Ordering)
**Definition**: Threads acquire lock in the order they requested it (FIFO).

```java
import java.util.concurrent.locks.ReentrantLock;

private final ReentrantLock fairLock = new ReentrantLock(true);  // Fair = true

fairLock.lock();
try {
    // Threads acquire in FIFO order
} finally {
    fairLock.unlock();
}
```

**Characteristics**:
- FIFO thread ordering
- Prevents thread starvation
- Higher overhead (must maintain queue)
- No starvation possible

**When to Use**: Long-running operations where fairness is important

---

#### B. Unfair Locks (Barging)
**Definition**: Threads compete for lock; new thread can jump ahead in queue.

```java
private final ReentrantLock unfairLock = new ReentrantLock(false);  // Fair = false

unfairLock.lock();
try {
    // Threads compete; new thread can acquire before waiting threads
} finally {
    unfairLock.unlock();
}
```

**Characteristics**:
- Better throughput
- Lower overhead
- Can cause thread starvation
- Default behavior

**When to Use**: Performance critical, fairness not important

---

### 5. Classification by Scope

#### A. Object-Level Locks (Intrinsic)
**Definition**: Lock associated with a specific object instance.

```java
public synchronized void method() {
    // Lock on 'this' object
}

synchronized(obj) {
    // Lock on 'obj'
}
```

**Scope**: Each object has separate lock
**Use Case**: Protecting instance data

---

#### B. Class-Level Locks (Static Locks)
**Definition**: Lock associated with the Class object.

```java
public static synchronized void method() {
    // Lock on the Class object
}

synchronized(ClassName.class) {
    // Lock on ClassName.class
}
```

**Scope**: Shared across all instances
**Use Case**: Protecting static data

---

#### C. Custom Lock Scoping
**Definition**: Developer defines which objects/resources share locks.

```java
public class Account {
    private final Object lockA = new Object();
    private final Object lockB = new Object();
    
    public void transfer() {
        synchronized(lockA) {  // Lock A controls fieldA
            // ...
        }
        synchronized(lockB) {  // Lock B controls fieldB
            // ...
        }
    }
}
```

---

### 6. Classification by Reentrancy

#### A. Reentrant Locks
**Definition**: Same thread can acquire the same lock multiple times.

```java
import java.util.concurrent.locks.ReentrantLock;

private final ReentrantLock lock = new ReentrantLock();

public void outerMethod() {
    lock.lock();
    try {
        innerMethod();  // Same thread acquires lock again (allowed)
    } finally {
        lock.unlock();
    }
}

public void innerMethod() {
    lock.lock();  // Same thread acquires again (reentrancy)
    try {
        // Work
    } finally {
        lock.unlock();
    }
}
```

**Characteristics**:
- Maintains acquisition count
- Lock released only after all releases
- Prevents deadlock when same thread needs lock again
- Default for most Java locks

---

#### B. Non-Reentrant Locks
**Definition**: Same thread cannot acquire the same lock twice.

```java
public class NonReentrantLock {
    private Thread owner = null;
    private int count = 0;
    
    public synchronized void lock() throws IllegalMonitorStateException {
        if (owner == Thread.currentThread()) {
            throw new IllegalMonitorStateException("Already locked by this thread");
        }
        owner = Thread.currentThread();
    }
}
```

**Problem**: Risk of deadlock if same thread tries to acquire

---

### 7. Classification by State

#### A. Exclusive Locks (Write Locks)
**Definition**: Only one thread can hold the lock exclusively.

```java
rwLock.writeLock().lock();
try {
    // Exclusive access - no other threads here
} finally {
    rwLock.writeLock().unlock();
}
```

---

#### B. Shared Locks (Read Locks)
**Definition**: Multiple threads can hold the lock simultaneously.

```java
rwLock.readLock().lock();
try {
    // Multiple readers here simultaneously
} finally {
    rwLock.readLock().unlock();
}
```

---

### 8. Advanced Lock Concepts

#### A. Pessimistic Locking vs Optimistic Locking

**Pessimistic Locking** (Blocking):
```java
// Assumes conflict will happen - acquire lock first
private final Object lock = new Object();

synchronized(lock) {
    read value
    modify value
    write value
}
```

**Optimistic Locking** (Non-blocking):
```java
// Assumes no conflict - check after modification
AtomicInteger value = new AtomicInteger(0);

int oldValue = value.get();
// Do work without lock
int newValue = oldValue + 1;
// Retry if someone else modified
while (!value.compareAndSet(oldValue, newValue)) {
    oldValue = value.get();
    newValue = oldValue + 1;
}
```

**When to use**:
- **Pessimistic**: High contention, complex operations
- **Optimistic**: Low contention, simple operations

---

#### B. Deadlock Prevention Strategies

**1. Lock Ordering** (Hierarchical):
```java
// Always acquire locks in same order
lock1.lock();
try {
    lock2.lock();
    try {
        // Work
    } finally {
        lock2.unlock();
    }
} finally {
    lock1.unlock();
}
```

**2. Timeout**:
```java
if (lock.tryLock(1, TimeUnit.SECONDS)) {
    try {
        // Work
    } finally {
        lock.unlock();
    }
} else {
    // Handle timeout
}
```

**3. Lock-Free Approach**:
```java
// Use immutable objects and thread-local storage
private final AtomicReference<Data> data = new AtomicReference<>();
```

---

### 9. Lock Comparison Table

| Lock Type | Use Case | Blocking | Fair | Features |
|-----------|----------|----------|------|----------|
| **Intrinsic (synchronized)** | Simple sync | Yes | No | Simple, automatic |
| **ReentrantLock** | Advanced control | Yes | Optional | Timeout, conditions |
| **Semaphore** | Resource throttling | Yes | Yes | Multiple permits |
| **ReadWriteLock** | Read-heavy | Yes | Optional | Multiple readers |
| **AtomicInteger** | Simple counters | No | N/A | Lock-free |
| **Volatile** | Flags, visibility | No | N/A | No mutual exclusion |
| **StampedLock** | High performance | Yes/No | No | Optimistic reads |

---

### 10. Practical Lock Selection Guide

```
Need to protect shared mutable state?
├─ Simple case?
│  ├─ Yes → Use synchronized
│  └─ No → Go to "Complex case"
├─ Complex case?
│  ├─ Need timeout? → ReentrantLock
│  ├─ Need fairness? → ReentrantLock(true)
│  ├─ Need multiple conditions? → ReentrantLock + Condition
│  └─ Read-heavy? → ReadWriteLock
├─ Simple counters?
│  └─ Use AtomicInteger/Long
├─ Need visibility only?
│  └─ Use volatile
├─ Need to limit concurrent access?
│  └─ Use Semaphore
└─ Need thread-safe collection?
   └─ Use ConcurrentHashMap/BlockingQueue
```

---

## Synchronized Methods

### Overview
Use the `synchronized` keyword on method declaration to lock on the object instance (for instance methods) or the class (for static methods).

### Syntax
```java
public synchronized void methodName() {
    // Critical section - only one thread at a time
}
```

### How It Works
- **Instance Method**: Lock is acquired on the current object (`this`)
- **Static Method**: Lock is acquired on the Class object
- Lock is automatically released when method exits (normal or exception)

### Example
```java
public class SynchronizedMethodBankAccount {
    private double balance;
    
    public synchronized void deposit(double amount) {
        balance += amount;  // Only one thread executes this at a time
    }
    
    public synchronized void withdraw(double amount) throws Exception {
        if (balance >= amount) {
            balance -= amount;
        } else {
            throw new Exception("Insufficient funds");
        }
    }
    
    public synchronized double getBalance() {
        return balance;
    }
}
```

### Advantages
- Simple and easy to use
- Automatic lock release
- Clear intent

### Disadvantages
- Locks entire method (granularity issue)
- Cannot interrupt waiting thread (no timeout)
- Only one lock per object
- Performance overhead if lock contention is high

---

## Synchronized Blocks

### Overview
Lock a specific code block instead of the entire method, providing finer-grained control.

### Syntax
```java
synchronized(lockObject) {
    // Critical section
}
```

### How It Works
- Acquires lock on `lockObject` when entering block
- Releases lock when exiting block
- Only code inside the block is protected

### Example
```java
public class SynchronizedBlockBankAccount {
    private double balance;
    private final Object lock = new Object();
    
    public void deposit(double amount) {
        // Non-critical work without lock
        validateAmount(amount);
        
        synchronized(lock) {
            // Only this section is synchronized
            balance += amount;
        }
        
        // More non-critical work
        logTransaction(amount);
    }
    
    public void withdraw(double amount) throws Exception {
        synchronized(lock) {
            if (balance >= amount) {
                balance -= amount;
            } else {
                throw new Exception("Insufficient funds");
            }
        }
    }
    
    public double getBalance() {
        synchronized(lock) {
            return balance;
        }
    }
}
```

### Advantages
- Fine-grained control (lock specific code, not entire method)
- Better performance (non-critical code runs in parallel)
- Can use custom lock objects
- Nested locks possible

### Disadvantages
- More verbose than synchronized methods
- Developer responsible for proper lock management
- Easy to make mistakes with nested locks (deadlock risk)

---

## ReentrantLock

### Overview
`ReentrantLock` from `java.util.concurrent.locks` provides explicit lock management with advanced features. More flexible than synchronized but requires manual lock/unlock.

### Syntax
```java
private final ReentrantLock lock = new ReentrantLock();

lock.lock();
try {
    // Critical section
} finally {
    lock.unlock();
}
```

### How It Works
- **Explicit Locking**: Manual `lock()` and `unlock()` calls
- **Reentrant**: Same thread can acquire same lock multiple times
- Must use try-finally to ensure lock release
- Never use try-catch alone (exception might skip unlock)

### Key Features

#### 1. Fair Locking
```java
private final ReentrantLock lock = new ReentrantLock(true);  // Fair
```
- When `fair=true`: Threads acquire lock in FIFO order
- When `fair=false` (default): Threads compete without order
- Fair locks have performance overhead

#### 2. Try Lock with Timeout
```java
if (lock.tryLock(1, TimeUnit.SECONDS)) {
    try {
        // Critical section
    } finally {
        lock.unlock();
    }
} else {
    System.out.println("Could not acquire lock within 1 second");
}
```
- Doesn't block indefinitely
- Useful to prevent deadlocks
- Returns false if lock not acquired

#### 3. Lock Interruption
```java
try {
    lock.lockInterruptibly();
    try {
        // Critical section
    } finally {
        lock.unlock();
    }
} catch (InterruptedException e) {
    System.out.println("Thread was interrupted while waiting for lock");
}
```
- Thread can be interrupted while waiting
- Throws InterruptedException if interrupted

#### 4. Conditions (Wait/Notify with ReentrantLock)
```java
private final ReentrantLock lock = new ReentrantLock();
private final Condition condition = lock.newCondition();

public void produce() {
    lock.lock();
    try {
        while (buffer.isFull()) {
            condition.await();  // Wait until buffer has space
        }
        buffer.put(item);
        condition.signalAll();  // Notify waiting consumers
    } finally {
        lock.unlock();
    }
}

public void consume() {
    lock.lock();
    try {
        while (buffer.isEmpty()) {
            condition.await();
        }
        Item item = buffer.take();
        condition.signalAll();
    } finally {
        lock.unlock();
    }
}
```

### Example: Bank Account with ReentrantLock
```java
public class ReentrantLockBankAccount {
    private double balance;
    private final ReentrantLock lock = new ReentrantLock();
    
    public void deposit(double amount) {
        lock.lock();
        try {
            balance += amount;
        } finally {
            lock.unlock();
        }
    }
    
    public void withdraw(double amount) throws Exception {
        lock.lock();
        try {
            if (balance >= amount) {
                balance -= amount;
            } else {
                throw new Exception("Insufficient funds");
            }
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
```

### Advantages
- More flexible than synchronized
- Fairness support
- Timeout capability
- Interruptible locking
- Multiple conditions per lock
- Better performance in low-contention scenarios

### Disadvantages
- More complex (manual lock/unlock)
- Easy to forget unlock() (use try-finally)
- Slightly more overhead than synchronized for simple cases

---

## Volatile

### Overview
`volatile` keyword ensures visibility of variables across threads but does NOT provide atomicity or mutual exclusion.

### Syntax
```java
private volatile boolean flag = false;
private volatile int counter = 0;
```

### How It Works
- Tells JVM that variable value can change outside normal flow
- Prevents compiler optimizations that cache variable value
- Every read gets fresh value from memory
- Every write immediately visible to other threads
- No lock acquired (no mutual exclusion)

### Example
```java
public class VolatileExample {
    private volatile boolean running = true;
    private volatile int value = 0;
    
    public void stopExecution() {
        running = false;  // All threads immediately see this change
    }
    
    public void worker() {
        while (running) {
            // Loop exits immediately when running becomes false
            System.out.println(value);
        }
    }
    
    public void incrementNotSafe() {
        value++;  // NOT ATOMIC - still has race condition
        // Multiple threads can read, increment, write same value
    }
}
```

### When to Use
- **Flags**: boolean flags that signal state changes
- **Configuration**: variables that configuration threads update
- **Reference Updates**: when only reference assignment matters, not object state

### When NOT to Use
- When multiple operations need atomicity
- When compound operations needed (read-modify-write)
- For counters or accumulators (use Atomic or Lock)

### Limitations
```java
private volatile int counter = 0;

// This is NOT atomic - race condition still exists
counter++;  // Read current value
            // Add 1
            // Write back value
            // Between read and write, another thread might modify counter
```

---

## Atomic Variables

### Overview
`java.util.concurrent.atomic` package provides atomic variables that guarantee atomicity without explicit locking. Uses Compare-And-Swap (CAS) internally.

### Common Atomic Classes
- `AtomicInteger`
- `AtomicLong`
- `AtomicBoolean`
- `AtomicReference<T>`
- `AtomicIntegerArray`

### How CAS Works
Compare-And-Swap is a hardware-level operation:
```
if (current_value == expected_value) {
    current_value = new_value;
    return true;
}
return false;
```

### Example: AtomicInteger
```java
public class AtomicCounterExample {
    private AtomicInteger counter = new AtomicInteger(0);
    
    public void increment() {
        counter.incrementAndGet();  // Atomic operation
    }
    
    public int getCount() {
        return counter.get();  // Atomic read
    }
    
    public int getAndIncrement() {
        return counter.getAndIncrement();  // Get old value, then increment
    }
    
    public void addAmount(int delta) {
        counter.addAndGet(delta);  // Atomic add
    }
    
    public void compareAndSwap() {
        // Atomically set to new value only if current matches expected
        counter.compareAndSet(5, 10);  // If counter==5, set to 10
    }
}
```

### Atomic Operations
- `get()` / `set(value)`
- `getAndSet(newValue)` - get old, set new
- `incrementAndGet()` / `getAndIncrement()`
- `decrementAndGet()` / `getAndDecrement()`
- `addAndGet(delta)` / `getAndAdd(delta)`
- `compareAndSet(expect, update)` - CAS operation
- `getAndUpdate(updateFunction)` - apply function atomically
- `updateAndGet(updateFunction)`

### Performance Comparison
```java
public class AtomicVsSynchronized {
    // Synchronized version
    private static class SynchronizedCounter {
        private int value = 0;
        public synchronized void increment() { value++; }
        public synchronized int get() { return value; }
    }
    
    // Atomic version
    private static class AtomicCounterVersion {
        private AtomicInteger value = new AtomicInteger(0);
        public void increment() { value.incrementAndGet(); }
        public int get() { return value.get(); }
    }
}
```

**Result**: Atomic is significantly faster in high-contention scenarios because it doesn't block threads; instead, it retries CAS operation.

### Advantages
- Lock-free (non-blocking)
- Better performance than synchronized in high-contention
- Simple API
- No deadlock risk

### Disadvantages
- Limited to simple operations (no complex transactions)
- CAS can fail and retry (busy waiting in extreme cases)
- Cannot replace locks for complex multi-step operations

---

## Concurrent Collections

### Overview
Thread-safe collections from `java.util.concurrent` designed for multi-threaded use without external locking.

### ConcurrentHashMap
```java
public class ConcurrentHashMapExample {
    private ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
    
    public void put(String key, Integer value) {
        map.put(key, value);
    }
    
    public Integer get(String key) {
        return map.get(key);
    }
    
    public void putIfAbsent(String key, Integer value) {
        map.putIfAbsent(key, value);  // Atomic operation
    }
}
```

**How it works**: Uses **segment-based locking** (bucket segments). Multiple threads can read/write different segments simultaneously (higher concurrency than synchronized Map).

### CopyOnWriteArrayList
```java
public class CopyOnWriteArrayListExample {
    private CopyOnWriteArrayList<String> list = new CopyOnWriteArrayList<>();
    
    public void add(String element) {
        list.add(element);  // Creates new internal array copy on write
    }
    
    public void iterate() {
        for (String element : list) {
            System.out.println(element);  // Snapshot view, thread-safe
        }
    }
}
```

**How it works**: On every write (add/remove), creates a complete copy of array. Reads are lock-free. Expensive writes, cheap reads.
**Use when**: Many reads, few writes.

### BlockingQueue
```java
public class BlockingQueueExample {
    private BlockingQueue<Integer> queue = new LinkedBlockingQueue<>(10);
    
    public void produce() throws InterruptedException {
        queue.put(42);  // Blocks if queue full
    }
    
    public void consume() throws InterruptedException {
        Integer item = queue.take();  // Blocks if queue empty
    }
    
    public void tryConsume() {
        Integer item = queue.poll(1, TimeUnit.SECONDS);  // Timeout
    }
}
```

**Use for**: Producer-consumer pattern, thread-safe bounded queues.

### Advantages
- Thread-safe without external locking
- Better performance than synchronized collections
- Lock-free reads (CopyOnWriteArrayList)
- Segment-based locking (ConcurrentHashMap)

### Disadvantages
- Limited operations (can't combine operations atomically)
- Memory overhead (CopyOnWriteArrayList)
- Can't guarantee consistency across multiple operations

---

## Lock Comparisons

### 1. Synchronized vs ReentrantLock

| Feature | Synchronized | ReentrantLock |
|---------|-------------|---------------|
| Lock Type | Intrinsic (built-in) | Explicit |
| Unlock | Automatic | Manual (try-finally) |
| Fairness | No (unfair by default) | Optional (configurable) |
| Timeout | No | Yes (tryLock) |
| Interruptible | No | Yes (lockInterruptibly) |
| Multiple Conditions | No | Yes (Condition) |
| Performance | Good for simple cases | Better in high contention |
| Complexity | Simple | More complex |
| Error Prone | Less | More (forgot unlock) |

**When to use Synchronized**: Simple cases, low contention, prefer simplicity
**When to use ReentrantLock**: Need timeout, fairness, or multiple conditions

### 2. Synchronized vs Volatile

| Feature | Synchronized | Volatile |
|---------|-------------|----------|
| Mutual Exclusion | Yes | No |
| Atomicity | Yes (for block) | No |
| Visibility | Yes | Yes |
| Lock | Yes | No |
| Performance | Slower | Faster |
| Use Case | Shared mutable state | Flags, visibility |

### 3. Synchronized vs Atomic

| Feature | Synchronized | Atomic |
|---------|-------------|---------|
| Blocking | Yes (blocks threads) | No (non-blocking) |
| Performance | Slower in high contention | Faster in high contention |
| Operations | Any | Simple (get/set/increment) |
| Complexity | Lower | Higher (CAS retry loops) |
| Deadlock Risk | Yes | No |
| Use Case | Complex operations | Simple counters/flags |

### 4. Volatile vs Atomic

| Feature | Volatile | Atomic |
|---------|----------|--------|
| Atomicity | No | Yes |
| Visibility | Yes | Yes |
| Performance | Fastest | Fast |
| Operations | Single assignment | Compound (increment, CAS) |
| Use Case | Flags, references | Counters, accumulators |

---

## Lock Hierarchies & Ordering

### Deadlock Prevention
**Rule**: Always acquire locks in the same order.

```java
// WRONG - Deadlock risk
Thread 1: lock(A) -> lock(B)
Thread 2: lock(B) -> lock(A)

// CORRECT - No deadlock
Thread 1: lock(A) -> lock(B)
Thread 2: lock(A) -> lock(B)  // Same order
```

### Example: Transfer Between Accounts
```java
public class TransferSafely {
    private ReentrantLock lock1 = new ReentrantLock();
    private ReentrantLock lock2 = new ReentrantLock();
    private double account1Balance = 1000;
    private double account2Balance = 500;
    
    public void transferMoney(double amount) {
        // Always acquire locks in same order to prevent deadlock
        ReentrantLock firstLock, secondLock;
        double firstBalance, secondBalance;
        
        if (System.identityHashCode(lock1) < System.identityHashCode(lock2)) {
            firstLock = lock1;
            secondLock = lock2;
        } else {
            firstLock = lock2;
            secondLock = lock1;
        }
        
        firstLock.lock();
        try {
            secondLock.lock();
            try {
                account1Balance -= amount;
                account2Balance += amount;
            } finally {
                secondLock.unlock();
            }
        } finally {
            firstLock.unlock();
        }
    }
}
```

---

## Best Practices

### 1. Choose the Right Synchronization
```
Need simple mutual exclusion?        -> synchronized
Need timeout or fairness?            -> ReentrantLock
Need visibility only?                -> volatile
Need atomic simple operation?        -> AtomicInteger/AtomicBoolean
Need thread-safe collection?         -> ConcurrentHashMap / BlockingQueue
```

### 2. Keep Critical Sections Small
```java
// BAD - Long critical section
synchronized(lock) {
    longCalculation();       // Blocks other threads
    moreCalculation();
    databaseQuery();
    fileOperation();
}

// GOOD - Only protect shared state
result1 = longCalculation();
result2 = moreCalculation();
dbResult = databaseQuery();

synchronized(lock) {
    sharedState = result1 + result2 + dbResult;  // Only brief lock
}
```

### 3. Always Use Try-Finally with Explicit Locks
```java
// WRONG - Exception might skip unlock
lock.lock();
try {
    riskyOperation();  // Might throw exception
} catch (Exception e) {
    lock.unlock();
}

// CORRECT - Always unlocks even on exception
lock.lock();
try {
    riskyOperation();
} finally {
    lock.unlock();  // Always executed
}
```

### 4. Avoid Nested Locks If Possible
```java
// RISKY - Nested locks, deadlock potential
synchronized(lockA) {
    synchronized(lockB) {
        // Complex nested logic
    }
}

// BETTER - Single lock if possible
synchronized(lockA) {
    // All operations under one lock
}
```

### 5. Document Lock Ordering
```java
public class BankTransferService {
    // LOCKS MUST BE ACQUIRED IN ORDER: accountLock1 -> accountLock2
    private final ReentrantLock accountLock1;
    private final ReentrantLock accountLock2;
    
    public void transfer() {
        accountLock1.lock();
        try {
            accountLock2.lock();
            try {
                // Transfer logic
            } finally {
                accountLock2.unlock();
            }
        } finally {
            accountLock1.unlock();
        }
    }
}
```

### 6. Use Read-Write Locks for Read-Heavy Workloads
```java
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ReadWriteExample {
    private ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private String data = "initial";
    
    public String readData() {
        rwLock.readLock().lock();
        try {
            return data;  // Multiple readers simultaneously
        } finally {
            rwLock.readLock().unlock();
        }
    }
    
    public void writeData(String newData) {
        rwLock.writeLock().lock();
        try {
            data = newData;  // Exclusive write access
        } finally {
            rwLock.writeLock().unlock();
        }
    }
}
```

### 7. Avoid Lock When Unnecessary
```java
// WRONG - Lock on immutable reference assignment
private Object obj;
public synchronized void setObj(Object newObj) {
    obj = newObj;  // Reference assignment is atomic
}

// BETTER - No lock needed
private volatile Object obj;  // Visibility is enough
public void setObj(Object newObj) {
    obj = newObj;
}
```

### 8. Prefer Composition Over Inheritance
```java
// WRONG - Synchronize entire class
public class MyClass extends SynchronizedClass {
    public synchronized void myMethod() {
        // Sync on entire method
    }
}

// BETTER - Fine-grained control
public class MyClass {
    private final SomeClass delegate = new SomeClass();
    private final ReentrantLock lock = new ReentrantLock();
    
    public void myMethod() {
        lock.lock();
        try {
            delegate.doSomething();  // Only protect what's needed
        } finally {
            lock.unlock();
        }
    }
}
```

---

## Common Pitfalls

### 1. Race Conditions on Multiple Operations
```java
// WRONG - Check-then-act race condition
if (balance >= amount) {     // Thread A: checks balance is 100, proceeds
    balance -= amount;       // Thread B: also checks, balance is 100
}                            // Both threads proceed, balance can go negative

// CORRECT - Atomic operation
synchronized(lock) {
    if (balance >= amount) {
        balance -= amount;   // Only one thread at a time
    }
}
```

### 2. Forgotten Synchronization
```java
// WRONG - Counter with volatile only
private volatile int counter = 0;
public void increment() {
    counter++;  // Race condition: read, increment, write
}

// CORRECT - Use atomic or synchronized
private AtomicInteger counter = new AtomicInteger(0);
public void increment() {
    counter.incrementAndGet();  // Atomic
}
```

### 3. Synchronizing on Wrong Object
```java
// WRONG - Synchronizing on different objects (no mutual exclusion)
Object lock1 = new Object();
Object lock2 = new Object();
synchronized(lock1) { /* ... */ }
synchronized(lock2) { /* ... */ }  // Different locks, both can run!

// CORRECT - Same lock object
Object lock = new Object();
synchronized(lock) { /* ... */ }
synchronized(lock) { /* ... */ }  // Same lock, mutual exclusion
```

### 4. Deadlock with Timeouts Not Handled
```java
// RISKY - Ignoring timeout result
if (lock.tryLock(1, TimeUnit.SECONDS)) {
    try {
        // Protected code
    } finally {
        lock.unlock();
    }
}
// Silently fails if lock not acquired

// BETTER - Handle timeout explicitly
if (lock.tryLock(1, TimeUnit.SECONDS)) {
    try {
        // Protected code
    } finally {
        lock.unlock();
    }
} else {
    throw new TimeoutException("Could not acquire lock");
}
```

### 5. Holding Lock During I/O Operations
```java
// WRONG - Blocks other threads during I/O
synchronized(lock) {
    database.query();  // Slow I/O operation
    file.write();      // Slow I/O operation
}

// CORRECT - I/O outside critical section
data = database.query();  // Outside lock
result = process(data);
synchronized(lock) {
    sharedState = result;  // Only lock for shared state
}
file.write(result);  // Outside lock
```

---

## Summary Table: Which Lock to Use?

| Scenario | Recommended | Why |
|----------|------------|-----|
| Simple synchronization | `synchronized` | Easy, automatic unlock |
| Need timeout | `ReentrantLock` | Explicit timeout support |
| Flag/visibility | `volatile` | Lightweight, no mutual exclusion needed |
| Counter/accumulator | `AtomicInteger` | Non-blocking, high performance |
| Many reads, few writes | `CopyOnWriteArrayList` | Cheap reads |
| Thread-safe map | `ConcurrentHashMap` | Segment-based locking |
| Producer-consumer | `BlockingQueue` | Built-in coordination |
| Read-heavy workload | `ReadWriteLock` | Multiple concurrent readers |
| Fair scheduling | `ReentrantLock(true)` | FIFO thread ordering |
| Complex multi-step transaction | `ReentrantLock` + `Condition` | Multiple conditions, explicit control |
| Limit concurrent access | `Semaphore` | Multiple permits support |
| Non-blocking operations | `AtomicReference` | CAS-based, lock-free |

---

## Conclusion

Locks are fundamental to safe multithreading:

1. **Start Simple**: Use `synchronized` unless you need advanced features
2. **Understand Lock Types**: Know the differences between intrinsic, explicit, fair, unfair, blocking, non-blocking
3. **Measure Before Optimizing**: Don't prematurely switch to complex locks
4. **Protect Shared Mutable State**: Every access must be synchronized
5. **Document Lock Strategy**: Make it clear what each lock protects and its ordering
6. **Keep Critical Sections Small**: Maximize parallelism
7. **Test Under Load**: Race conditions often hide in light load testing
8. **Consider Lock-Free Alternatives**: Atomic variables, immutability, thread-local storage

Remember: The best lock is the one you don't need. Consider thread-local storage, immutability, or message passing before reaching for locks.

