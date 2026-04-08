package com.multithreading.threading.synchronization;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Example 6: ATOMIC TYPES - Lock-free Synchronization
 *
 * AtomicInteger provides atomic operations without explicit synchronization
 * Uses low-level CPU operations for high performance
 *
 * Perfect for:
 * - Simple counters
 * - Flags
 * - Accumulators
 */
class AtomicCounterExample {

    // ✅ Atomic counter - thread-safe without synchronization
    private AtomicInteger counter = new AtomicInteger(0);
    private AtomicInteger errors = new AtomicInteger(0);

    /**
     * Atomic increment
     */
    public void increment() {
        counter.incrementAndGet();  // Atomic operation
    }

    /**
     * Get current value
     */
    public int getCount() {
        return counter.get();
    }

    /**
     * Compare and swap - atomic conditional update
     */
    public boolean compareAndSwap(int expectedValue, int newValue) {
        return counter.compareAndSet(expectedValue, newValue);
    }

    /**
     * Add and get
     */
    public int addAndGet(int delta) {
        return counter.addAndGet(delta);
    }

    /**
     * Get and set
     */
    public int getAndSet(int newValue) {
        return counter.getAndSet(newValue);
    }

    public void recordError() {
        errors.incrementAndGet();
    }

    public int getErrorCount() {
        return errors.get();
    }
}

/**
 * Comparison: AtomicInteger vs synchronized
 */
class AtomicVsSynchronized {
    // Version 1: Using synchronized
    static class SynchronizedCounter {
        private int count = 0;

        public synchronized void increment() {
            count++;
        }

        public synchronized int getCount() {
            return count;
        }
    }

    // Version 2: Using AtomicInteger
    static class AtomicCounterVersion {
        private AtomicInteger count = new AtomicInteger(0);

        public void increment() {
            count.incrementAndGet();
        }

        public int getCount() {
            return count.get();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        final int NUM_THREADS = 10;
        final int INCREMENTS_PER_THREAD = 1000;

        System.out.println("=== Atomic vs Synchronized ===\n");

        // Test 1: Synchronized version
        System.out.println("Test 1: Synchronized Counter");
        SynchronizedCounter syncCounter = new SynchronizedCounter();

        Thread[] syncThreads = new Thread[NUM_THREADS];
        long startSync = System.currentTimeMillis();

        for (int i = 0; i < NUM_THREADS; i++) {
            syncThreads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    syncCounter.increment();
                }
            });
            syncThreads[i].start();
        }

        for (Thread t : syncThreads) {
            t.join();
        }

        long endSync = System.currentTimeMillis();
        long syncTime = endSync - startSync;

        System.out.println("Final count: " + syncCounter.getCount());
        System.out.println("Time taken: " + syncTime + "ms");

        // Test 2: Atomic version
        System.out.println("\nTest 2: Atomic Counter");
        AtomicCounterVersion atomicCounter = new AtomicCounterVersion();

        Thread[] atomicThreads = new Thread[NUM_THREADS];
        long startAtomic = System.currentTimeMillis();

        for (int i = 0; i < NUM_THREADS; i++) {
            atomicThreads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    atomicCounter.increment();
                }
            });
            atomicThreads[i].start();
        }

        for (Thread t : atomicThreads) {
            t.join();
        }

        long endAtomic = System.currentTimeMillis();
        long atomicTime = endAtomic - startAtomic;

        System.out.println("Final count: " + atomicCounter.getCount());
        System.out.println("Time taken: " + atomicTime + "ms");

        // Comparison
        System.out.println("\n=== COMPARISON ===");
        System.out.println("Expected result: " + (NUM_THREADS * INCREMENTS_PER_THREAD));
        System.out.println("Synchronized time: " + syncTime + "ms");
        System.out.println("Atomic time: " + atomicTime + "ms");
        System.out.println("Speedup: " + ((double)syncTime / atomicTime) + "x faster with Atomic");
    }
}

/**
 * Test Case: AtomicCounterExample
 */
class TestAtomic {
    public static void main(String[] args) throws InterruptedException {
        AtomicCounterExample example = new AtomicCounterExample();

        System.out.println("=== Atomic Operations Demo ===\n");

        // Create worker threads
        Thread[] workers = new Thread[5];
        for (int i = 0; i < 5; i++) {
            final int workerId = i;
            workers[i] = new Thread(() -> {
                System.out.println("Worker-" + workerId + " starting");
                for (int j = 0; j < 100; j++) {
                    example.increment();
                    if (j % 25 == 0 && j > 0) {
                        System.out.println("  Worker-" + workerId + " progress: " + j);
                    }
                }
                System.out.println("Worker-" + workerId + " finished");
            }, "Worker-" + i);
        }

        long startTime = System.currentTimeMillis();

        for (Thread t : workers) {
            t.start();
        }

        for (Thread t : workers) {
            t.join();
        }

        long endTime = System.currentTimeMillis();

        System.out.println("\n=== RESULTS ===");
        System.out.println("Expected count: " + (5 * 100) + " = 500");
        System.out.println("Actual count: " + example.getCount());
        System.out.println("Correct: " + (example.getCount() == 500));
        System.out.println("Time taken: " + (endTime - startTime) + "ms");

        System.out.println("\n=== Atomic Operations ===");
        System.out.println("Before: count = " + example.getCount());

        // Add 50
        int result = example.addAndGet(50);
        System.out.println("After addAndGet(50): " + result);

        // Compare and swap
        boolean swapped = example.compareAndSwap(550, 1000);
        System.out.println("compareAndSwap(550, 1000): " + swapped);
        System.out.println("Count after swap: " + example.getCount());

        // Get and set
        int oldValue = example.getAndSet(0);
        System.out.println("getAndSet(0): old value = " + oldValue + ", new value = " + example.getCount());

        System.out.println("\n=== Key Advantages of Atomic ===");
        System.out.println("✓ No explicit locking - better performance");
        System.out.println("✓ Lock-free algorithm using CPU operations");
        System.out.println("✓ Perfect for counters and simple values");
        System.out.println("✓ Methods like CAS (Compare-And-Swap) are atomic");
        System.out.println("✓ Better scalability for highly concurrent scenarios");
    }
}


