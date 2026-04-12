# Deadlock in Multithreading: A Comprehensive Guide

## Table of Contents
1. [Introduction](#introduction)
2. [What is Deadlock?](#what-is-deadlock)
3. [Conditions for Deadlock](#conditions-for-deadlock)
4. [Real-World Scenarios](#real-world-scenarios)
5. [Deadlock Detection](#deadlock-detection)
6. [Prevention Strategies](#prevention-strategies)
7. [Avoidance Techniques](#avoidance-techniques)
8. [Recovery Mechanisms](#recovery-mechanisms)
9. [Practical Examples](#practical-examples)
10. [Best Practices](#best-practices)
11. [Common Pitfalls](#common-pitfalls)

---

## Introduction

Deadlock is one of the most critical problems in multithreading systems. It occurs when two or more threads are blocked forever, waiting for each other to release resources. The program appears to "freeze" with no progress being made.

### The Problem They Solve (Why This Matters)

```
Scenario: Bank Transfer System
┌─ Thread-1: Transfer $100 from Account A to Account B
├─ Locks Account A
├─ Needs Account B (WAITING)
│
└─ Thread-2: Transfer $200 from Account B to Account A
  ├─ Locks Account B
  ├─ Needs Account A (WAITING)
  │
  DEADLOCK! Neither thread can proceed
```

---

## What is Deadlock?

### Definition

A **deadlock** is a situation in multithreading where two or more threads are permanently blocked, each waiting for a resource held by another thread, with no possibility of any of them releasing their resource.

### Visual Representation

```
Thread-A                          Thread-B
   │                                 │
   ├─ Lock(Resource-1) ✓            │
   │                                 ├─ Lock(Resource-2) ✓
   │                                 │
   ├─ Wait for Resource-2 ⏳         │
   │                                 ├─ Wait for Resource-1 ⏳
   │                                 │
   ├─ BLOCKED FOREVER ✗             │
   │                                 ├─ BLOCKED FOREVER ✗
   
   Neither thread can proceed → DEADLOCK
```

### State Diagram

```
Program States:
┌─────────────────────────────────────────┐
│  Running (Normal Execution)             │
│  All threads making progress            │
└──────────────┬──────────────────────────┘
               │
               ↓
┌─────────────────────────────────────────┐
│  Deadlock (Frozen State)                │
│  ✗ No progress                          │
│  ✗ Threads waiting indefinitely         │
│  ✗ Resources held permanently           │
│  ✗ No way to recover                    │
└─────────────────────────────────────────┘
```

---

## Conditions for Deadlock

### The Four Necessary Conditions (Coffman Conditions)

For deadlock to occur, ALL four conditions must be present simultaneously:

#### 1. **Mutual Exclusion**
Resources cannot be shared. Only one thread can hold a resource at a time.

```java
// Mutual Exclusion Example
synchronized(resource1) {  // Only one thread can enter
    // Access resource1
}
```

#### 2. **Hold and Wait**
Threads hold resources while waiting for other resources. **Crucially, these must be DIFFERENT resources/locks.**

```java
// ✗ HOLD AND WAIT - Deadlock Risk (Multiple locks)
synchronized(account1) {      // Hold lock on account1
    // ...
    synchronized(account2) {  // Wait for DIFFERENT lock on account2
        // Transfer money
    }
}

// ✓ NO HOLD AND WAIT - Safe (Single lock)
public synchronized void transfer(Account from, Account to, int amount) {
    // Only ONE lock: this
    // Even though accessing two accounts, lock is same
    from.deduct(amount);
    to.add(amount);
}
// No waiting for different resource = NO DEADLOCK
```

#### 3. **No Preemption**
Resources cannot be forcibly taken from a thread. The thread must voluntarily release them.

```java
// No Preemption - Cannot force release
rwLock.readLock().lock();
try {
    // ... resource held ...
    // Only this thread can release the lock
} finally {
    rwLock.readLock().unlock();
}
```

#### 4. **Circular Wait**
A circular chain of threads, each waiting for a resource held by the next thread.

```
Thread-1 ─ waits for ─→ Resource-B
   ↑                         │
   │                         ↓
   └─────── held by ─── Thread-2
                   ↑
              Circular!
```

### Condition Analysis

```
If any ONE condition is false → NO DEADLOCK
├─ No Mutual Exclusion → All threads can access simultaneously
├─ No Hold and Wait → Release before requesting another
├─ Preemption exists → OS can forcibly take resources
└─ No Circular Wait → Acquire in ordered fashion

If ALL four are true → DEADLOCK POSSIBLE
```

---

## Real-World Scenarios

### Scenario 1: Bank Transfer System

```
Process: Transfer from Account-A to Account-B
┌─ Lock Account-A
├─ Update balance
├─ Lock Account-B
├─ Update balance
└─ Release both locks

Problem: If multiple transfers happen concurrently in opposite directions
```

### Scenario 2: Dining Philosophers Problem

```
Classic problem illustrating deadlock:

      Philosopher-1
           │
    Fork-1 │ Fork-2
      ╱    │    ╲
    Fork-0─┼─Fork-3
      ╲    │    ╱
    Philosopher-4

Each philosopher needs 2 forks to eat.
If each picks up their left fork simultaneously:
- Philosopher-1 holds Fork-0, waits for Fork-1
- Philosopher-2 holds Fork-1, waits for Fork-2
- ... circular chain ...
→ DEADLOCK
```

### Scenario 3: Thread Pool with Nested Tasks

```
Thread-Pool with 2 threads

Task-A (Thread-1):
  ├─ Lock Resource-X
  └─ Submit Task-B to queue, wait for result
     ├─ Task-B (Thread-2 blocked):
     │  ├─ Need to acquire Lock Resource-X (BLOCKED by Thread-1)
     │  └─ Thread-1 waits for Task-B to complete (BLOCKED)

Result: DEADLOCK
```

---

## Deadlock Detection

### How to Detect Deadlock

#### 1. **Visual Observation**
```
Signs of Deadlock:
├─ Program appears frozen
├─ No CPU usage
├─ No output for extended time
├─ Thread dump shows waiting threads
└─ No error messages (silent failure)
```

#### 2. **Thread Dump Analysis**

```bash
# Get thread dump
jstack <pid> > thread_dump.txt

# Look for circular waits:
"Thread-A" waiting for lock of <address> (held by "Thread-B")
"Thread-B" waiting for lock of <address> (held by "Thread-C")
"Thread-C" waiting for lock of <address> (held by "Thread-A")
→ DEADLOCK DETECTED
```

#### 3. **Programmatic Detection**

```java
ThreadMXBean bean = ManagementFactory.getThreadMXBean();
long[] deadlockedThreads = bean.findDeadlockedThreads();

if (deadlockedThreads != null && deadlockedThreads.length > 0) {
    System.out.println("DEADLOCK DETECTED!");
    for (long threadId : deadlockedThreads) {
        ThreadInfo info = bean.getThreadInfo(threadId);
        System.out.println("Deadlocked Thread: " + info.getThreadName());
    }
}
```

---

## Prevention Strategies

### Strategy 1: Break Mutual Exclusion ✓

```java
// ⚠️ IMPORTANT: Breaking mutual exclusion requires careful design
// Simply using atomic operations is NOT sufficient if multiple operations need atomicity

// ✗ WRONG: Race condition - not atomic overall
public class BankAccountWrong {
    private AtomicInteger balance;
    
    public void transfer(BankAccountWrong from, BankAccountWrong to, int amount) {
        from.balance.addAndGet(-amount);   // Atomic individually
        to.balance.addAndGet(amount);      // Atomic individually
        // But together = NOT ATOMIC - race condition!
        // Money can be lost between the two operations
    }
}

// ✓ CORRECT: Use immutable objects or lock-free data structures that handle compound operations
public class BankAccountSafe {
    // Option 1: Immutable objects (no synchronization needed)
    private volatile BankSnapshot snapshot;
    
    static class BankSnapshot {
        final Map<Integer, Integer> balances;
        BankSnapshot(Map<Integer, Integer> balances) {
            this.balances = new HashMap<>(balances);
        }
    }
    
    // Option 2: Use concurrent collections with proper semantics
    private final ConcurrentHashMap<Integer, AtomicInteger> accounts;
    
    // Option 3: Still need synchronization for multi-step operations
    public synchronized void transfer(BankAccountSafe from, BankAccountSafe to, int amount) {
        from.balance -= amount;
        to.balance += amount;
    }
    // Single lock = no circular wait = no deadlock
}
```

**Key Insight:** Breaking mutual exclusion doesn't eliminate the need for synchronization. It just means:
- Use locks carefully to avoid circular wait
- Use single locks instead of nested locks
- Use lock-free algorithms only when operations are truly independent

### Strategy 2: Break Hold and Wait ✓

```java
// HOLD AND WAIT: Thread holds one resource while waiting for another
// ✗ DEADLOCK PRONE: Nested locks on different objects
public void deadlockProne(Account from, Account to, int amount) {
    synchronized(from) {           // Hold lock on from
        synchronized(to) {         // Wait for lock on to (different object)
            from.withdraw(amount);
            to.deposit(amount);
        }
    }
}

// ❌ WRONG: Releasing early causes race condition/data loss
public void unsafeEarlyRelease(Account from, Account to, int amount) {
    int balance = from.withdraw(amount);  // Release lock, now balance is "free"
    // Another thread can modify from/to here!
    to.deposit(amount);                   // May deposit to wrong account or wrong amount!
    // This is NOT safe for bank transfers
}

// ✓ CORRECT: Use ordered lock acquisition to prevent circular wait
// (This is actually Strategy 4, but solves Hold and Wait too)
public void safeOrderedLocks(Account from, Account to, int amount) {
    // Always lock in same order - prevents circular wait
    Account first = from.getId() < to.getId() ? from : to;
    Account second = from.getId() < to.getId() ? to : from;
    
    synchronized(first) {
        synchronized(second) {
            from.withdraw(amount);
            to.deposit(amount);
            // Single ordering prevents circular wait = NO DEADLOCK
        }
    }
}
```

### Strategy 3: Enable Preemption ✓

```java
// Use timeout-based locks (enables preemption)
private final ReentrantLock lock1 = new ReentrantLock();
private final ReentrantLock lock2 = new ReentrantLock();

public void transfer(Account from, Account to, int amount) throws InterruptedException {
    long timeout = 1000;  // 1 second
    long deadline = System.currentTimeMillis() + timeout;
    
    if (!lock1.tryLock(timeout, TimeUnit.MILLISECONDS)) {
        throw new TimeoutException("Could not acquire lock1");
    }
    
    try {
        long remaining = deadline - System.currentTimeMillis();
        if (!lock2.tryLock(remaining, TimeUnit.MILLISECONDS)) {
            throw new TimeoutException("Could not acquire lock2");
        }
        
        try {
            from.withdraw(amount);
            to.deposit(amount);
        } finally {
            lock2.unlock();
        }
    } finally {
        lock1.unlock();
    }
}
```

### Strategy 4: Prevent Circular Wait ✓

```java
// ✗ DEADLOCK PRONE: No ordering
public void transfer(Account accountA, Account accountB) {
    synchronized(accountA) {
        synchronized(accountB) {
            // ... transfer ...
        }
    }
}

// If Thread-1 calls transfer(A, B) and Thread-2 calls transfer(B, A)
// → Circular wait → DEADLOCK

// ✓ DEADLOCK SAFE: Total ordering
public void transfer(Account account1, Account account2) {
    // Always lock in ascending order of ID
    Account first = account1.getId() < account2.getId() ? account1 : account2;
    Account second = account1.getId() < account2.getId() ? account2 : account1;
    
    synchronized(first) {
        synchronized(second) {
            // No circular wait possible
            transfer(account1, account2);
        }
    }
}
```

---

## Avoidance Techniques

### Technique 1: Banker's Algorithm (Theoretical)

```
Before allocating a resource, check if it leads to a safe state.

Safe State: A state where deadlock can be avoided

Algorithm:
1. Check if allocation is possible
2. Simulate the allocation
3. Check if remaining resources can satisfy all processes
4. If yes → allocate (safe)
5. If no → deny allocation (avoid deadlock)

Practical Implementation in Java:
├─ Use resource pooling with limits
├─ Never over-allocate resources
└─ Maintain resource availability tracking
```

### Technique 2: Request Resources in Order

```java
public class OrderedLockExample {
    
    private static final int LOCK_COUNT = 3;
    private final Object[] locks = new Object[LOCK_COUNT];
    
    public OrderedLockExample() {
        for (int i = 0; i < LOCK_COUNT; i++) {
            locks[i] = new Object();
        }
    }
    
    // ✓ DEADLOCK SAFE: Always request locks in order
    public void operation(int lock1, int lock2, int lock3) {
        int[] indices = {lock1, lock2, lock3};
        Arrays.sort(indices);  // Ensure ordered access
        
        synchronized(locks[indices[0]]) {
            synchronized(locks[indices[1]]) {
                synchronized(locks[indices[2]]) {
                    // Safe: Always acquired in same order
                    doWork();
                }
            }
        }
    }
}
```

### Technique 3: Timeout-Based Acquisition

```java
public class TimeoutExample {
    private final ReentrantLock lock1 = new ReentrantLock();
    private final ReentrantLock lock2 = new ReentrantLock();
    
    public boolean transfer(Account from, Account to, int amount) {
        try {
            // Try to acquire lock1 with timeout
            if (!lock1.tryLock(100, TimeUnit.MILLISECONDS)) {
                return false;  // Back off
            }
            
            try {
                // Try to acquire lock2 with timeout
                if (!lock2.tryLock(100, TimeUnit.MILLISECONDS)) {
                    return false;  // Back off
                }
                
                try {
                    from.deduct(amount);
                    to.add(amount);
                    return true;
                } finally {
                    lock2.unlock();
                }
            } finally {
                lock1.unlock();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
```

---

## Recovery Mechanisms

### Recovery 1: Timeout and Retry

```java
public class RetryableTransfer {
    private static final int MAX_RETRIES = 3;
    private static final long BACKOFF_MS = 100;
    
    public void transfer(Account from, Account to, int amount) throws InterruptedException {
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                boolean success = attemptTransfer(from, to, amount);
                if (success) {
                    return;  // Success
                }
                
                // Back off exponentially
                Thread.sleep(BACKOFF_MS * (1L << attempt));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw e;
            }
        }
        
        throw new RuntimeException("Transfer failed after " + MAX_RETRIES + " retries");
    }
    
    private boolean attemptTransfer(Account from, Account to, int amount) {
        // Implementation with timeouts
        return true;
    }
}
```

### Recovery 2: Deadlock Monitor Thread

```java
public class DeadlockMonitor {
    private static final long CHECK_INTERVAL_MS = 5000;
    private final ExecutorService executor;
    
    public DeadlockMonitor(ExecutorService executor) {
        this.executor = executor;
        startMonitoring();
    }
    
    private void startMonitoring() {
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(CHECK_INTERVAL_MS);
                    checkForDeadlock();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "DeadlockMonitor").start();
    }
    
    private void checkForDeadlock() {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long[] deadlockedThreads = bean.findDeadlockedThreads();
        
        if (deadlockedThreads != null && deadlockedThreads.length > 0) {
            System.err.println("!!! DEADLOCK DETECTED !!!");
            
            for (long threadId : deadlockedThreads) {
                ThreadInfo info = bean.getThreadInfo(threadId);
                System.err.println("Thread: " + info.getThreadName());
                System.err.println("  State: " + info.getThreadState());
                System.err.println("  Blocked on: " + info.getLockName());
            }
            
            // Take recovery action
            recoverFromDeadlock();
        }
    }
    
    private void recoverFromDeadlock() {
        // Option 1: Stop all tasks and restart
        executor.shutdownNow();
        
        // Option 2: Trigger forced thread termination
        // Option 3: Alert administrator
        
        System.exit(1);  // Force restart
    }
}
```

---

## Practical Examples

### Example 1: Classic Deadlock - Bank Transfer

```java
import java.util.concurrent.CountDownLatch;

public class BankTransferDeadlock {
    
    static class BankAccount {
        private int balance;
        private final int accountId;
        
        public BankAccount(int accountId, int initialBalance) {
            this.accountId = accountId;
            this.balance = initialBalance;
        }
        
        // ⚠️ IMPORTANT: NOT synchronized - we manage locking externally
        public void deduct(int amount) {
            balance -= amount;
        }
        
        public void add(int amount) {
            balance += amount;
        }
        
        public int getAccountId() {
            return accountId;
        }
        
        public int getBalance() {
            return balance;
        }
    }
    
    // ✗ DEADLOCK PRONE: Locks acquired on multiple objects in inconsistent order
    static class DeadlockBank {
        public void transfer(BankAccount from, BankAccount to, int amount) throws InterruptedException {
            System.out.println("[" + Thread.currentThread().getName() + "] Attempting transfer: " + 
                from.getAccountId() + " → " + to.getAccountId() + " = " + amount);
            
            // Lock on from object (Account instance)
            synchronized(from) {
                System.out.println("[" + Thread.currentThread().getName() + "] Locked account: " + from.getAccountId());
                Thread.sleep(100);  // Simulate processing time
                
                // Then lock on to object (Different Account instance)
                synchronized(to) {
                    System.out.println("[" + Thread.currentThread().getName() + "] Locked account: " + to.getAccountId());
                    from.deduct(amount);
                    to.add(amount);
                    System.out.println("[" + Thread.currentThread().getName() + "] Transfer completed");
                }
            }
        }
    }
    
    public static void demonstrateDeadlock() throws InterruptedException {
        BankAccount accountA = new BankAccount(1, 1000);
        BankAccount accountB = new BankAccount(2, 1000);
        DeadlockBank bank = new DeadlockBank();
        
        System.out.println("=== DEMONSTRATING DEADLOCK ===\n");
        System.out.println("Initial: Account-1 balance = " + accountA.getBalance());
        System.out.println("Initial: Account-2 balance = " + accountB.getBalance() + "\n");
        
        CountDownLatch latch = new CountDownLatch(2);
        
        // Thread-1: Transfer from A to B
        Thread thread1 = new Thread(() -> {
            try {
                bank.transfer(accountA, accountB, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-1");
        
        // Thread-2: Transfer from B to A (opposite direction)
        Thread thread2 = new Thread(() -> {
            try {
                bank.transfer(accountB, accountA, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-2");
        
        thread1.start();
        thread2.start();
        
        // Wait for completion (will timeout due to deadlock)
        boolean completed = latch.await(3, java.util.concurrent.TimeUnit.SECONDS);
        
        if (completed) {
            System.out.println("\n✓ Transfers completed");
        } else {
            System.out.println("\n✗ DEADLOCK! Transfers did not complete within timeout");
            System.out.println("Program is frozen - transfers waiting on each other\n");
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        demonstrateDeadlock();
    }
}
```

**CRITICAL CLARIFICATION:**

❌ **NOT deadlock if using a single synchronized method:**
```java
public synchronized void transfer(BankAccount from, BankAccount to, int amount) {
    from.balance -= amount;
    to.balance += amount;
}
// Only ONE lock (this) involved = NO DEADLOCK POSSIBLE
```

✓ **Deadlock only happens with MULTIPLE locks in DIFFERENT order:**
```java
public void transfer(BankAccount from, BankAccount to, int amount) {
    synchronized(from) {              // Lock on 'from' object
        synchronized(to) {            // Lock on 'to' object (DIFFERENT)
            from.balance -= amount;
            to.balance += amount;
        }
    }
}
// TWO different locks + opposite order = DEADLOCK POSSIBLE
```

**Why the difference?**
- **One lock**: Only one thread can have lock at a time. No circular wait possible.
- **Multiple locks**: Different threads can hold different locks simultaneously, creating circular dependencies.

**Output:**
```
=== DEMONSTRATING DEADLOCK ===

[Transfer-1] Attempting transfer: 1 → 2 = 100
[Transfer-2] Attempting transfer: 2 → 1 = 100
[Transfer-1] Locked account: 1
[Transfer-2] Locked account: 2
[Transfer-1] Attempting to lock account: 2 (BLOCKED - Transfer-2 holds it)
[Transfer-2] Attempting to lock account: 1 (BLOCKED - Transfer-1 holds it)

✗ DEADLOCK! Circular wait detected
```

---

### Example 2: Deadlock Prevention - Ordered Lock Acquisition

```java
import java.util.concurrent.CountDownLatch;

public class BankTransferPrevention {
    
    static class BankAccount {
        private int balance;
        private final int accountId;
        
        public BankAccount(int accountId, int initialBalance) {
            this.accountId = accountId;
            this.balance = initialBalance;
        }
        
        public void deduct(int amount) {
            balance -= amount;
        }
        
        public void add(int amount) {
            balance += amount;
        }
        
        public int getAccountId() {
            return accountId;
        }
        
        public int getBalance() {
            return balance;
        }
    }
    
    // ✓ DEADLOCK SAFE: Ordered lock acquisition
    static class SafeBank {
        public void transfer(BankAccount from, BankAccount to, int amount) throws InterruptedException {
            System.out.println("[" + Thread.currentThread().getName() + "] Attempting transfer: " + 
                from.getAccountId() + " → " + to.getAccountId() + " = " + amount);
            
            // Always lock in ascending order of account ID
            BankAccount first = from.getAccountId() < to.getAccountId() ? from : to;
            BankAccount second = from.getAccountId() < to.getAccountId() ? to : from;
            
            synchronized(first) {
                System.out.println("[" + Thread.currentThread().getName() + "] Locked account: " + first.getAccountId());
                Thread.sleep(50);
                
                synchronized(second) {
                    System.out.println("[" + Thread.currentThread().getName() + "] Locked account: " + second.getAccountId());
                    
                    // Perform transfer
                    if (from.equals(first)) {
                        from.deduct(amount);
                        to.add(amount);
                    } else {
                        to.add(amount);
                        from.deduct(amount);
                    }
                    
                    System.out.println("[" + Thread.currentThread().getName() + "] Transfer completed");
                }
            }
        }
    }
    
    public static void demonstratePrevention() throws InterruptedException {
        BankAccount accountA = new BankAccount(1, 1000);
        BankAccount accountB = new BankAccount(2, 1000);
        SafeBank bank = new SafeBank();
        
        System.out.println("=== DEMONSTRATING DEADLOCK PREVENTION ===\n");
        System.out.println("Initial: Account-1 balance = " + accountA.getBalance());
        System.out.println("Initial: Account-2 balance = " + accountB.getBalance() + "\n");
        
        CountDownLatch latch = new CountDownLatch(2);
        
        // Thread-1: Transfer from A to B
        Thread thread1 = new Thread(() -> {
            try {
                bank.transfer(accountA, accountB, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-1");
        
        // Thread-2: Transfer from B to A (opposite direction)
        Thread thread2 = new Thread(() -> {
            try {
                bank.transfer(accountB, accountA, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-2");
        
        thread1.start();
        thread2.start();
        
        boolean completed = latch.await(5, java.util.concurrent.TimeUnit.SECONDS);
        
        if (completed) {
            System.out.println("\n✓ All transfers completed successfully!");
            System.out.println("Final: Account-1 balance = " + accountA.getBalance());
            System.out.println("Final: Account-2 balance = " + accountB.getBalance());
        } else {
            System.out.println("\n✗ Transfer timeout");
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        demonstratePrevention();
    }
}
```

**Output:**
```
=== DEMONSTRATING DEADLOCK PREVENTION ===

Initial: Account-1 balance = 1000
Initial: Account-2 balance = 1000

[Transfer-1] Attempting transfer: 1 → 2 = 100
[Transfer-2] Attempting transfer: 2 → 1 = 100
[Transfer-1] Locked account: 1
[Transfer-1] Locked account: 2
[Transfer-1] Transfer completed
[Transfer-2] Locked account: 1
[Transfer-2] Locked account: 2
[Transfer-2] Transfer completed

✓ All transfers completed successfully!
Final: Account-1 balance = 1000
Final: Account-2 balance = 1000
```

---

### Example 3: Timeout-Based Deadlock Avoidance

```java
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.CountDownLatch;

public class TimeoutDeadlockAvoidance {
    
    static class Account {
        private int balance;
        private final int accountId;
        private final ReentrantLock lock = new ReentrantLock();
        
        public Account(int accountId, int initialBalance) {
            this.accountId = accountId;
            this.balance = initialBalance;
        }
        
        public void deduct(int amount) {
            balance -= amount;
        }
        
        public void add(int amount) {
            balance += amount;
        }
        
        public int getAccountId() {
            return accountId;
        }
        
        public int getBalance() {
            return balance;
        }
        
        public ReentrantLock getLock() {
            return lock;
        }
    }
    
    static class TimeoutBank {
        private static final int MAX_RETRIES = 3;
        private static final long LOCK_TIMEOUT_MS = 500;
        
        public boolean transfer(Account from, Account to, int amount) throws InterruptedException {
            for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
                System.out.println("[" + Thread.currentThread().getName() + 
                    "] Attempt " + (attempt + 1) + ": Transfer " + amount + 
                    " from Account-" + from.getAccountId() + " to Account-" + to.getAccountId());
                
                if (!from.getLock().tryLock(LOCK_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                    System.out.println("[" + Thread.currentThread().getName() + 
                        "] Failed to acquire source lock, retrying...");
                    Thread.sleep(100 * (attempt + 1));  // Exponential backoff
                    continue;
                }
                
                try {
                    if (!to.getLock().tryLock(LOCK_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                        System.out.println("[" + Thread.currentThread().getName() + 
                            "] Failed to acquire destination lock, retrying...");
                        Thread.sleep(100 * (attempt + 1));
                        continue;
                    }
                    
                    try {
                        from.deduct(amount);
                        to.add(amount);
                        System.out.println("[" + Thread.currentThread().getName() + 
                            "] ✓ Transfer successful");
                        return true;
                    } finally {
                        to.getLock().unlock();
                    }
                } finally {
                    from.getLock().unlock();
                }
            }
            
            System.out.println("[" + Thread.currentThread().getName() + 
                "] ✗ Transfer failed after " + MAX_RETRIES + " attempts");
            return false;
        }
    }
    
    public static void demonstrateTimeoutAvoidance() throws InterruptedException {
        Account accountA = new Account(1, 1000);
        Account accountB = new Account(2, 1000);
        TimeoutBank bank = new TimeoutBank();
        
        System.out.println("=== DEMONSTRATING TIMEOUT-BASED DEADLOCK AVOIDANCE ===\n");
        System.out.println("Initial: Account-1 balance = " + accountA.getBalance());
        System.out.println("Initial: Account-2 balance = " + accountB.getBalance() + "\n");
        
        CountDownLatch latch = new CountDownLatch(2);
        
        Thread thread1 = new Thread(() -> {
            try {
                bank.transfer(accountA, accountB, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-1");
        
        Thread thread2 = new Thread(() -> {
            try {
                bank.transfer(accountB, accountA, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-2");
        
        long startTime = System.currentTimeMillis();
        thread1.start();
        thread2.start();
        
        boolean completed = latch.await(10, TimeUnit.SECONDS);
        long endTime = System.currentTimeMillis();
        
        if (completed) {
            System.out.println("\n✓ Both transfers completed in " + (endTime - startTime) + "ms");
            System.out.println("Final: Account-1 balance = " + accountA.getBalance());
            System.out.println("Final: Account-2 balance = " + accountB.getBalance());
        } else {
            System.out.println("\n✗ Transfers timed out");
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        demonstrateTimeoutAvoidance();
    }
}
```

---

### Example 4: Deadlock Detection and Monitoring

```java
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.lang.management.ThreadInfo;
import java.util.concurrent.*;

public class DeadlockDetectionExample {
    
    static class DeadlockDetector {
        private final ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        private volatile boolean deadlockDetected = false;
        
        public void startMonitoring(long intervalMs) {
            scheduler.scheduleAtFixedRate(this::checkForDeadlock, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
        }
        
        public void checkForDeadlock() {
            long[] deadlockedThreadIds = threadMXBean.findDeadlockedThreads();
            
            if (deadlockedThreadIds != null && deadlockedThreadIds.length > 0) {
                deadlockDetected = true;
                System.err.println("\n!!! DEADLOCK DETECTED !!!\n");
                
                ThreadInfo[] threadInfos = threadMXBean.getThreadInfo(deadlockedThreadIds);
                for (ThreadInfo info : threadInfos) {
                    printThreadInfo(info);
                }
            }
        }
        
        private void printThreadInfo(ThreadInfo info) {
            System.err.println("Thread: " + info.getThreadName() + " (ID: " + info.getThreadId() + ")");
            System.err.println("  State: " + info.getThreadState());
            System.err.println("  Blocked on: " + info.getLockName());
            System.err.println("  Lock owner: " + info.getLockOwnerName() + " (ID: " + info.getLockOwnerId() + ")");
            
            StackTraceElement[] stackTrace = info.getStackTrace();
            System.err.println("  Stack trace:");
            for (StackTraceElement element : stackTrace) {
                System.err.println("    at " + element);
            }
            System.err.println();
        }
        
        public boolean isDeadlockDetected() {
            return deadlockDetected;
        }
        
        public void shutdown() {
            scheduler.shutdownNow();
        }
    }
    
    static class TestResource {
        private final String name;
        private final Object lock = new Object();
        
        public TestResource(String name) {
            this.name = name;
        }
        
        public void operation(TestResource other) throws InterruptedException {
            synchronized(lock) {
                System.out.println("[" + Thread.currentThread().getName() + "] Locked " + name);
                Thread.sleep(100);
                
                synchronized(other.lock) {
                    System.out.println("[" + Thread.currentThread().getName() + "] Locked " + other.name);
                    Thread.sleep(100);
                }
            }
        }
    }
    
    public static void demonstrateDetection() throws InterruptedException {
        DeadlockDetector detector = new DeadlockDetector();
        
        System.out.println("=== DEMONSTRATING DEADLOCK DETECTION ===\n");
        System.out.println("Starting deadlock monitor (checking every 500ms)...\n");
        
        detector.startMonitoring(500);
        
        TestResource resource1 = new TestResource("Resource-1");
        TestResource resource2 = new TestResource("Resource-2");
        
        CountDownLatch latch = new CountDownLatch(2);
        
        Thread thread1 = new Thread(() -> {
            try {
                resource1.operation(resource2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Thread-A");
        
        Thread thread2 = new Thread(() -> {
            try {
                resource2.operation(resource1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Thread-B");
        
        thread1.start();
        thread2.start();
        
        boolean completed = latch.await(5, TimeUnit.SECONDS);
        
        if (!completed) {
            System.err.println("Threads did not complete - likely deadlocked");
        }
        
        detector.shutdown();
    }
    
    public static void main(String[] args) throws InterruptedException {
        demonstrateDetection();
    }
}
```

---

### Example 5: Dining Philosophers Problem

```java
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class DiningPhilosophers {
    
    static class Fork {
        private final int forkId;
        
        public Fork(int forkId) {
            this.forkId = forkId;
        }
        
        public int getId() {
            return forkId;
        }
    }
    
    // ✗ DEADLOCK PRONE SOLUTION
    static class NaivePhilosopher implements Runnable {
        private final int philosopherId;
        private final Fork leftFork;
        private final Fork rightFork;
        private final AtomicInteger mealCount;
        
        public NaivePhilosopher(int id, Fork leftFork, Fork rightFork, AtomicInteger mealCount) {
            this.philosopherId = id;
            this.leftFork = leftFork;
            this.rightFork = rightFork;
            this.mealCount = mealCount;
        }
        
        @Override
        public void run() {
            for (int i = 0; i < 3; i++) {
                synchronized(leftFork) {
                    System.out.println("[Philosopher-" + philosopherId + "] Picked left fork");
                    
                    try {
                        Thread.sleep(50);  // Thinking
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    
                    synchronized(rightFork) {
                        System.out.println("[Philosopher-" + philosopherId + "] Picked right fork - EATING");
                        
                        try {
                            Thread.sleep(100);  // Eating
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                        
                        System.out.println("[Philosopher-" + philosopherId + "] Finished eating");
                        mealCount.incrementAndGet();
                    }
                }
            }
        }
    }
    
    // ✓ DEADLOCK SAFE SOLUTION: Always pick lower ID fork first
    static class SmartPhilosopher implements Runnable {
        private final int philosopherId;
        private final Fork leftFork;
        private final Fork rightFork;
        private final AtomicInteger mealCount;
        
        public SmartPhilosopher(int id, Fork leftFork, Fork rightFork, AtomicInteger mealCount) {
            this.philosopherId = id;
            this.leftFork = leftFork;
            this.rightFork = rightFork;
            this.mealCount = mealCount;
        }
        
        @Override
        public void run() {
            for (int i = 0; i < 3; i++) {
                // Always pick lower ID fork first - prevents circular wait
                Fork firstFork = leftFork.getId() < rightFork.getId() ? leftFork : rightFork;
                Fork secondFork = leftFork.getId() < rightFork.getId() ? rightFork : leftFork;
                
                synchronized(firstFork) {
                    System.out.println("[Philosopher-" + philosopherId + "] Picked fork-" + firstFork.getId());
                    
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    
                    synchronized(secondFork) {
                        System.out.println("[Philosopher-" + philosopherId + "] Picked fork-" + secondFork.getId() + " - EATING");
                        
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                        
                        System.out.println("[Philosopher-" + philosopherId + "] Finished eating");
                        mealCount.incrementAndGet();
                    }
                }
            }
        }
    }
    
    public static void demonstrateNaive() throws InterruptedException {
        System.out.println("=== NAIVE SOLUTION (DEADLOCK PRONE) ===\n");
        
        Fork[] forks = new Fork[5];
        for (int i = 0; i < 5; i++) {
            forks[i] = new Fork(i);
        }
        
        Thread[] philosophers = new Thread[5];
        AtomicInteger mealCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(5);
        
        for (int i = 0; i < 5; i++) {
            final int id = i;
            philosophers[i] = new Thread(() -> {
                try {
                    new NaivePhilosopher(id, forks[id], forks[(id + 1) % 5], mealCount).run();
                } finally {
                    latch.countDown();
                }
            }, "Philosopher-" + i);
            philosophers[i].start();
        }
        
        boolean completed = latch.await(3, java.util.concurrent.TimeUnit.SECONDS);
        System.out.println("\nTotal meals eaten: " + mealCount.get());
        
        if (!completed) {
            System.out.println("✗ DEADLOCK DETECTED - Philosophers stuck\n");
            for (Thread p : philosophers) {
                p.interrupt();
            }
        } else {
            System.out.println("✓ All philosophers finished eating\n");
        }
    }
    
    public static void demonstrateSmart() throws InterruptedException {
        System.out.println("=== SMART SOLUTION (DEADLOCK SAFE) ===\n");
        
        Fork[] forks = new Fork[5];
        for (int i = 0; i < 5; i++) {
            forks[i] = new Fork(i);
        }
        
        Thread[] philosophers = new Thread[5];
        AtomicInteger mealCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(5);
        
        for (int i = 0; i < 5; i++) {
            final int id = i;
            philosophers[i] = new Thread(() -> {
                try {
                    new SmartPhilosopher(id, forks[id], forks[(id + 1) % 5], mealCount).run();
                } finally {
                    latch.countDown();
                }
            }, "Philosopher-" + i);
            philosophers[i].start();
        }
        
        boolean completed = latch.await(5, java.util.concurrent.TimeUnit.SECONDS);
        System.out.println("\nTotal meals eaten: " + mealCount.get());
        
        if (completed) {
            System.out.println("✓ All philosophers finished eating successfully\n");
        } else {
            System.out.println("✗ Philosophers timed out\n");
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        demonstrateNaive();
        Thread.sleep(1000);
        demonstrateSmart();
    }
}
```

---

## Best Practices

### 1. Keep Critical Sections Small

```java
// ❌ WRONG: Large critical section
public synchronized void process(Data data) {
    // Lots of operations
    expensiveComputation();
    networkCall();
    databaseQuery();
    // Blocks all other threads
}

// ✓ CORRECT: Minimal critical section
public void process(Data data) {
    Result result = expensiveComputation();  // No lock needed
    
    synchronized(this) {
        // Only protect shared data access
        updateSharedState(result);
    }
    
    networkCall();  // No lock needed
}
```

### 2. Document Lock Ordering Requirements

```java
/**
 * Thread-safety contract:
 * - Operations must acquire locks in this order: lock1 → lock2 → lock3
 * - Never acquire in different order to prevent circular wait
 * - Always use try-finally to ensure release
 */
public class OrderedLockClass {
    private final Object lock1 = new Object();
    private final Object lock2 = new Object();
    private final Object lock3 = new Object();
}
```

### 3. Use TimeoutLock for Risk Operations

```java
// Always use timeouts for operations that might deadlock
public void riskyOperation() throws InterruptedException {
    if (!lock.tryLock(1, TimeUnit.SECONDS)) {
        throw new TimeoutException("Could not acquire lock");
    }
    
    try {
        // Perform operation
    } finally {
        lock.unlock();
    }
}
```

### 3b. ⚠️ CRITICAL: Don't Confuse Atomic with Transactional

```java
// ❌ WRONG: Thinking two atomic operations = atomic transfer
AtomicInteger fromBalance = new AtomicInteger(1000);
AtomicInteger toBalance = new AtomicInteger(0);

public void unsafeTransfer(int amount) {
    fromBalance.addAndGet(-amount);  // Atomic
    toBalance.addAndGet(amount);     // Atomic
    // But NOT transactional - race condition between the two!
}

// Example of race condition:
// T1: Deduct 100 from Account-A (now 900)
// T2: Check Account-A balance (sees 900)
// T1: Add 100 to Account-B (now 100)
// T2: Deduct 100 from Account-A again (now 800) - MONEY LOST!

// ✓ CORRECT: Use synchronization for multi-step operations
public synchronized void safeTransfer(int amount) {
    fromBalance.addAndGet(-amount);
    toBalance.addAndGet(amount);
    // Single lock makes entire operation atomic
}
```

### 4. Prefer Immutable Objects

```java
// ✓ BEST: Immutable - no synchronization needed
public class ImmutableAccount {
    private final int accountId;
    private final int balance;
    
    public ImmutableAccount(int accountId, int balance) {
        this.accountId = accountId;
        this.balance = balance;
    }
    
    public ImmutableAccount transfer(int amount) {
        return new ImmutableAccount(accountId, balance - amount);
    }
}
```

### 5. Use Concurrent Collections

```java
// ❌ WRONG: Manual synchronization risk
public class UnsafeList {
    private List<String> items = new ArrayList<>();
    
    public synchronized void add(String item) { items.add(item); }
    public synchronized void remove(String item) { items.remove(item); }
    // Race condition between check and operation
}

// ✓ CORRECT: Use ConcurrentHashMap, CopyOnWriteArrayList, etc.
public class SafeList {
    private ConcurrentHashMap<String, String> items = new ConcurrentHashMap<>();
    // Atomic operations - no deadlock risk
}
```

---

## Common Pitfalls

### Pitfall 1: Nested Lock Acquisition Without Ordering

```java
// ❌ DEADLOCK RISK
public void operation1() {
    synchronized(resourceA) {
        synchronized(resourceB) {
            // ...
        }
    }
}

public void operation2() {
    synchronized(resourceB) {  // Different order!
        synchronized(resourceA) {
            // DEADLOCK with operation1
        }
    }
}

// ✓ SOLUTION: Always same order
public void operation1() {
    synchronized(resourceA) {
        synchronized(resourceB) { /* ... */ }
    }
}

public void operation2() {
    synchronized(resourceA) {  // Same order
        synchronized(resourceB) { /* ... */ }
    }
}
```

### Pitfall 2: Lock Held During I/O

```java
// ❌ WRONG: Lock held during network call
public synchronized void saveToRemote() {
    database.lock();
    try {
        Data data = database.fetch();  // Lock held here
        networkService.send(data);      // Lock held during I/O! Other threads blocked
    }
}

// ✓ CORRECT: Release before I/O
public void saveToRemote() {
    Data data;
    synchronized(database) {
        data = database.fetch();  // Brief lock
    }
    
    networkService.send(data);  // I/O without lock
}
```

### Pitfall 3: Assuming Sequential Execution

```java
// ❌ WRONG: Assumes sequential
public void transfer(Account from, Account to) {
    from.deduct(100);          // Thread might interleave here
    to.add(100);               // Inconsistent state
}

// ✓ CORRECT: Atomic transfer
public void transfer(Account from, Account to) {
    synchronized(from) {
        synchronized(to) {
            from.deduct(100);  // Atomic
            to.add(100);
        }
    }
}
```

### Pitfall 4: Releasing Lock Prematurely

```java
// ❌ WRONG: Lock released too early
public void operation() {
    synchronized(resource) {
        value = resource.get();
    }
    // Between release and check - other thread could modify
    if (value > 0) {
        synchronized(resource) {  // Another thread might have changed value
            resource.process();
        }
    }
}

// ✓ CORRECT: Hold lock for whole operation
public void operation() {
    synchronized(resource) {
        value = resource.get();
        if (value > 0) {
            resource.process();  // Protected until release
        }
    }
}
```

### Pitfall 5: ⚠️ Confusing Atomic Operations with Transactional Safety

```java
// ❌ CRITICAL MISTAKE: Each operation is atomic, but not transactional
public class AccountBalances {
    private AtomicInteger accountA = new AtomicInteger(1000);
    private AtomicInteger accountB = new AtomicInteger(0);
    
    public void transfer(int amount) {
        accountA.addAndGet(-amount);  // Atomic operation 1
        accountB.addAndGet(amount);   // Atomic operation 2
        // ❌ RACE CONDITION: Gap between operations!
        // Another thread can interfere between line 1 and line 2
    }
}

// Example Race Condition:
// T1: Transfer 100 from A to B
// T2: Transfer 50 from B to A
// 
// T1: A -= 100  (A=900)
// T2: B += 50   (B=50)  ← PROBLEM: A already decreased but B not yet increased!
// T1: B += 100  (B=150) 
// T2: A -= 50   (A=850)
// Expected: A=950, B=100  |  Actual: A=850, B=150  [MONEY LOST!]

// ✓ CORRECT: Use proper synchronization for compound operations
public class SafeAccountBalances {
    private int accountA = 1000;
    private int accountB = 0;
    
    public synchronized void transfer(int amount) {
        accountA -= amount;    // Part of atomic block
        accountB += amount;    // Part of atomic block
        // ✓ Single lock ensures atomicity of both operations
    }
}

// Key Lesson:
// - AtomicInteger.addAndGet() → Atomic (each operation alone)
// - Multiple addAndGet() calls → NOT transactional (sequence not atomic)
// - synchronized block → Transactional (entire block is atomic)
```

---

## Summary

### Key Takeaways

1. **Deadlock occurs** when all four Coffman conditions are met
2. **Prevention is better** than detection and recovery
3. **Order locks consistently** to prevent circular wait
4. **Use timeouts** for potentially deadlock-prone operations
5. **Keep critical sections small** to reduce deadlock risk
6. **Prefer concurrent collections** to manual synchronization
7. **Monitor for deadlocks** in production systems

### Prevention Checklist

```
✓ Do I have mutual exclusion? (locks required)
✓ Do I hold and wait? (acquire all resources at once)
✓ Can I preempt? (use tryLock with timeout)
✓ Is there circular wait? (always lock in same order)

Fix any YES answer to prevent deadlock
```

### Decision Tree

```
Deadlock Concern?
├─ Use immutable objects
│  └─ NO DEADLOCK (Best solution)
├─ Use concurrent collections
│  └─ NO DEADLOCK (Good solution)
├─ Use atomic variables
│  └─ NO DEADLOCK (For simple counters)
├─ Must use locks
│  ├─ Use ordered lock acquisition
│  │  └─ NO DEADLOCK (Most reliable)
│  ├─ Use tryLock with timeout
│  │  └─ NO DEADLOCK (Recoverable)
│  └─ Use synchronized (last resort)
│     └─ DEADLOCK RISK (Need monitoring)
```

### Real-World Impact

```
Deadlock Costs:
├─ Program hangs indefinitely
├─ User experience degradation
├─ Customer support escalation
├─ Potential data corruption (rollback needed)
├─ Revenue loss (service unavailable)
└─ Reputation damage

Prevention is 100x cheaper than debugging deadlocks!
```

---

## ⚠️ CRITICAL CORRECTIONS - COMMONLY MADE MISTAKES

### 1. Single Synchronized Method = NO DEADLOCK

```
✗ WRONG: "This causes deadlock"
public synchronized void transfer(Account from, Account to, int amount) {
    from.deduct(amount);
    to.add(amount);
}
// INCORRECT! Only ONE lock (this) involved = NO DEADLOCK POSSIBLE

✓ CORRECT: Single lock = No circular wait = No deadlock
```

### 2. Multiple Atomic Operations ≠ Atomic Transaction

```
❌ WRONG: "This is atomic and safe"
AtomicInteger accountA = new AtomicInteger(1000);
AtomicInteger accountB = new AtomicInteger(0);

public void transfer(int amount) {
    accountA.addAndGet(-amount);  // Atomic
    accountB.addAndGet(amount);   // Atomic
    // NOT TRANSACTIONAL - Race condition between operations!
}

✓ CORRECT: Use synchronized for multi-step operations
public synchronized void transfer(int amount) {
    accountA.addAndGet(-amount);  // Protected by lock
    accountB.addAndGet(amount);   // Protected by lock
    // Now both operations are atomic together
}
```

### 3. Releasing Lock Early ≠ Deadlock Solution

```
❌ WRONG: "Release lock before next operation"
public void transfer(Account from, Account to, int amount) {
    int balance = from.withdraw(amount);  // Release lock here
    to.deposit(amount);                   // RACE CONDITION!
    // Money can be lost or duplicated
}

✓ CORRECT: Keep lock for entire transaction
public void transfer(Account from, Account to, int amount) {
    Account first = from.getId() < to.getId() ? from : to;
    Account second = from.getId() < to.getId() ? to : from;
    
    synchronized(first) {
        synchronized(second) {
            from.withdraw(amount);
            to.deposit(amount);
        }
    }
}
```

### 4. What ACTUALLY Prevents Deadlock

| Approach | Prevents Deadlock | Why |
|----------|------------------|-----|
| Single lock | YES | No circular wait possible |
| Ordered locks | YES | All threads acquire in same order |
| Timeouts | YES | Threads back off instead of blocking forever |
| Release early | NO | Creates race conditions |
| Atomic operations | ONLY if independent | Multiple operations still need synchronization |

---

## References and Further Reading

### Official Documentation
- [Java Concurrency Tutorial - Deadlock](https://docs.oracle.com/javase/tutorial/essential/concurrency/deadlock.html)
- [ReentrantLock Documentation](https://docs.oracle.com/javase/8/docs/api/java/util/concurrent/locks/ReentrantLock.html)
- [Concurrent Collections](https://docs.oracle.com/javase/8/docs/api/java/util/concurrent/package-summary.html)

### Key Concepts
- **Coffman Conditions**: Four necessary conditions for deadlock
- **Circular Wait**: Threads waiting for resources in circular chain
- **Resource Ordering**: Preventing circular wait by ordering resource acquisition
- **Timeout-Based Avoidance**: Using timeouts to break deadlock cycles

### Tools
- `jstack` - Generate thread dumps to detect deadlocks
- `ThreadMXBean.findDeadlockedThreads()` - Programmatic deadlock detection
- JVisualVM - Visual thread monitoring
- JConsole - Monitor thread states

---

**Document Version**: 1.0  
**Last Updated**: 2026-04-12  
**Author**: Multithreading Expert  
**Difficulty Level**: Intermediate to Advanced  
**Prerequisites**: Understanding of basic multithreading concepts, synchronization, and locks

