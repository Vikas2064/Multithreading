package com.multithreading.threading.deadlock;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.lang.management.ThreadInfo;
import java.util.concurrent.*;

/**
 * Demonstrates programmatic DEADLOCK DETECTION and monitoring.
 *
 * Strategy:
 * 1. Create a background monitor thread
 * 2. Periodically check for deadlocked threads using ThreadMXBean
 * 3. When deadlock detected, log information and optionally recover
 * 4. Provides early warning in production systems
 */
public class DeadlockDetectionExample {

    static class DeadlockDetector {
        private final ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1, r -> {
            Thread t = new Thread(r, "DeadlockMonitor");
            t.setDaemon(true);
            return t;
        });
        private volatile boolean deadlockDetected = false;

        /**
         * Start monitoring for deadlocks at fixed interval
         */
        public void startMonitoring(long intervalMs) {
            System.out.println("[Monitor] Starting deadlock monitoring (interval: " + intervalMs + "ms)");
            scheduler.scheduleAtFixedRate(this::checkForDeadlock, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
        }

        /**
         * Check for deadlocked threads
         */
        private void checkForDeadlock() {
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

        /**
         * Print detailed information about deadlocked thread
         */
        private void printThreadInfo(ThreadInfo info) {
            System.err.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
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

        /**
         * Simulate an operation that might deadlock
         */
        public void operation(TestResource other) throws InterruptedException {
            synchronized(lock) {
                System.out.println("[" + Thread.currentThread().getName() + "] Locked " + name);
                Thread.sleep(100);

                System.out.println("[" + Thread.currentThread().getName() + "] Trying to lock " + other.name);
                synchronized(other.lock) {
                    System.out.println("[" + Thread.currentThread().getName() + "] ✓ Locked " + other.name);
                    Thread.sleep(100);
                }
            }
        }
    }

    public static void demonstrateDetection() throws InterruptedException {
        DeadlockDetector detector = new DeadlockDetector();

        System.out.println("=== DEMONSTRATING DEADLOCK DETECTION ===\n");
        System.out.println("Starting deadlock monitor (checking every 500ms)...\n");

        // Start monitoring
        detector.startMonitoring(500);

        TestResource resource1 = new TestResource("Resource-1");
        TestResource resource2 = new TestResource("Resource-2");

        CountDownLatch latch = new CountDownLatch(2);

        // Thread-A: Lock R1, then try R2
        Thread thread1 = new Thread(() -> {
            try {
                resource1.operation(resource2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Thread-A");

        // Thread-B: Lock R2, then try R1 (opposite order - DEADLOCK)
        Thread thread2 = new Thread(() -> {
            try {
                resource2.operation(resource1);  // Opposite order!
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Thread-B");

        long startTime = System.currentTimeMillis();
        thread1.start();
        thread2.start();

        boolean completed = latch.await(5, TimeUnit.SECONDS);
        long elapsedTime = System.currentTimeMillis() - startTime;

        System.out.println();
        if (!completed) {
            System.err.println("Threads did not complete - likely deadlocked");
            System.err.println("Elapsed time: " + elapsedTime + "ms");
        } else {
            System.out.println("✓ Threads completed in " + elapsedTime + "ms");
        }

        // Give monitor time to detect
        Thread.sleep(2000);

        if (detector.isDeadlockDetected()) {
            System.out.println("\nMonitor successfully detected deadlock!");
        }

        detector.shutdown();
    }

    public static void main(String[] args) throws InterruptedException {
        demonstrateDetection();
    }
}

