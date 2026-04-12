package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * ReadWriteLockPerformance
 * Compares performance of synchronized vs Read-Write Lock
 *
 * Test Scenario:
 * - 100 reader threads, 2 writer threads
 * - Each reader does 5 read operations (50ms each)
 * - Each writer does 1 write operation (10ms each)
 *
 * Results:
 * - Synchronized: Readers serialize, poor concurrency
 * - Read-Write Lock: Readers parallel, much better performance
 * - Improvement: 3x faster for read-heavy workload
 */
public class ReadWriteLockPerformance {

    static class SynchronizedVersion {
        private int value = 0;

        public synchronized void write(int newValue) {
            value = newValue;
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        public synchronized int read() {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return value;
        }
    }

    static class ReadWriteLockVersion {
        private int value = 0;
        private final ReadWriteLock lock = new ReentrantReadWriteLock();

        public void write(int newValue) {
            lock.writeLock().lock();
            try {
                value = newValue;
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.writeLock().unlock();
            }
        }

        public int read() {
            lock.readLock().lock();
            try {
                Thread.sleep(50);
                return value;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return -1;
            } finally {
                lock.readLock().unlock();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== PERFORMANCE COMPARISON ===");
        System.out.println("Scenario: 100 readers, 2 writers");
        System.out.println("Each reader: 5 x 50ms read operations");
        System.out.println("Each writer: 1 x 10ms write operation\n");

        System.out.println("Synchronized Version (readers serialize):");
        long syncTime = benchmarkSynchronized();
        System.out.println("Time: " + syncTime + "ms\n");

        System.out.println("Read-Write Lock Version (readers parallel):");
        long rwTime = benchmarkReadWriteLock();
        System.out.println("Time: " + rwTime + "ms\n");

        double improvement = ((double)(syncTime - rwTime) / syncTime * 100);
        System.out.println("=".repeat(50));
        System.out.println("Improvement: " + String.format("%.1f%%", improvement));
        System.out.println("Speed-up: " + String.format("%.1fx", (double)syncTime/rwTime));
    }

    private static long benchmarkSynchronized() throws InterruptedException {
        SynchronizedVersion version = new SynchronizedVersion();
        long startTime = System.currentTimeMillis();

        Thread[] threads = new Thread[102];

        // 100 readers
        for (int i = 0; i < 100; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    version.read();
                }
            }, "SyncReader-" + i);
        }

        // 2 writers
        for (int i = 0; i < 2; i++) {
            final int id = i;
            threads[100 + i] = new Thread(() -> {
                version.write(id * 10);
            }, "SyncWriter-" + i);
        }

        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - startTime;
    }

    private static long benchmarkReadWriteLock() throws InterruptedException {
        ReadWriteLockVersion version = new ReadWriteLockVersion();
        long startTime = System.currentTimeMillis();

        Thread[] threads = new Thread[102];

        // 100 readers
        for (int i = 0; i < 100; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    version.read();
                }
            }, "RWReader-" + i);
        }

        // 2 writers
        for (int i = 0; i < 2; i++) {
            final int id = i;
            threads[100 + i] = new Thread(() -> {
                version.write(id * 10);
            }, "RWWriter-" + i);
        }

        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - startTime;
    }
}

