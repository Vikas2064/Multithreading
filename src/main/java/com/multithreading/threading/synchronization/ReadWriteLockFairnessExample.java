package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CountDownLatch;

/**
 * ReadWriteLockFairnessExample
 * Demonstrates difference between fair and unfair Read-Write locks
 *
 * Fair Lock:
 * - Threads are granted locks in FIFO order
 * - Writers won't starve even with continuous readers
 *
 * Unfair Lock:
 * - Threads compete freely for locks
 * - Writers might starve if readers keep arriving
 */
public class ReadWriteLockFairnessExample {

    static class FairReadWriteExample {
        // Fair: Writers will not starve (FIFO ordering)
        private final ReadWriteLock fairLock = new ReentrantReadWriteLock(true);
        private final AtomicInteger readerCount = new AtomicInteger(0);
        private final AtomicInteger writerCount = new AtomicInteger(0);

        public void read() {
            fairLock.readLock().lock();
            try {
                readerCount.incrementAndGet();
                System.out.println("Reader: " + Thread.currentThread().getName() +
                    " (Active readers: " + readerCount.get() + ")");
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                readerCount.decrementAndGet();
                fairLock.readLock().unlock();
            }
        }

        public void write() {
            fairLock.writeLock().lock();
            try {
                writerCount.incrementAndGet();
                System.out.println("Writer: " + Thread.currentThread().getName() +
                    " (Active writers: " + writerCount.get() + ")");
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                writerCount.decrementAndGet();
                fairLock.writeLock().unlock();
            }
        }
    }

    static class UnfairReadWriteExample {
        // Unfair: Writers might starve with continuous readers
        private final ReadWriteLock unfairLock = new ReentrantReadWriteLock(false);
        private final AtomicInteger readerCount = new AtomicInteger(0);
        private final AtomicInteger writerCount = new AtomicInteger(0);

        public void read() {
            unfairLock.readLock().lock();
            try {
                readerCount.incrementAndGet();
                System.out.println("Reader: " + Thread.currentThread().getName() +
                    " (Active readers: " + readerCount.get() + ")");
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                readerCount.decrementAndGet();
                unfairLock.readLock().unlock();
            }
        }

        public void write() {
            unfairLock.writeLock().lock();
            try {
                writerCount.incrementAndGet();
                System.out.println("Writer: " + Thread.currentThread().getName() +
                    " (Active writers: " + writerCount.get() + ")");
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                writerCount.decrementAndGet();
                unfairLock.writeLock().unlock();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== FAIR READ-WRITE LOCK ===");
        System.out.println("Threads execute in FIFO order, writers won't starve\n");
        testFairLock();

        System.out.println("\n" + "=".repeat(60));
        System.out.println("=== UNFAIR READ-WRITE LOCK ===");
        System.out.println("Threads compete freely, writers might starve\n");
        testUnfairLock();
    }

    private static void testFairLock() throws InterruptedException {
        FairReadWriteExample example = new FairReadWriteExample();
        CountDownLatch latch = new CountDownLatch(20);

        long startTime = System.currentTimeMillis();

        // 18 readers
        for (int i = 0; i < 18; i++) {
            final int id = i;
            new Thread(() -> {
                example.read();
                latch.countDown();
            }, "FairReader-" + id).start();
        }

        // 2 writers
        for (int i = 0; i < 2; i++) {
            final int id = i;
            new Thread(() -> {
                example.write();
                latch.countDown();
            }, "FairWriter-" + id).start();
        }

        latch.await();
        long endTime = System.currentTimeMillis();

        System.out.println("\nFair Lock - Execution time: " + (endTime - startTime) + "ms");
    }

    private static void testUnfairLock() throws InterruptedException {
        UnfairReadWriteExample example = new UnfairReadWriteExample();
        CountDownLatch latch = new CountDownLatch(20);

        long startTime = System.currentTimeMillis();

        // 18 readers
        for (int i = 0; i < 18; i++) {
            final int id = i;
            new Thread(() -> {
                example.read();
                latch.countDown();
            }, "UnfairReader-" + id).start();
        }

        // 2 writers
        for (int i = 0; i < 2; i++) {
            final int id = i;
            new Thread(() -> {
                example.write();
                latch.countDown();
            }, "UnfairWriter-" + id).start();
        }

        latch.await();
        long endTime = System.currentTimeMillis();

        System.out.println("\nUnfair Lock - Execution time: " + (endTime - startTime) + "ms");
    }
}

