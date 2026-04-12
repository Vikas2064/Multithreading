package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

/**
 * CacheWithReadWriteLock
 * Real-world example of a thread-safe cache using Read-Write locks
 *
 * Demonstrates:
 * - Multiple readers can access cache simultaneously
 * - Writes are exclusive
 * - Better concurrency for read-heavy workloads
 */
public class CacheWithReadWriteLock {

    static class ThreadSafeCache<K, V> {
        private final Map<K, V> cache = new HashMap<>();
        private final ReadWriteLock lock = new ReentrantReadWriteLock();

        /**
         * Multiple threads can read simultaneously
         * No blocking between readers
         */
        public V get(K key) {
            lock.readLock().lock();
            try {
                V value = cache.get(key);
                System.out.println(Thread.currentThread().getName() + " read: " + key + " = " + value);
                Thread.sleep(50);  // Simulate read operation
                return value;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            } finally {
                lock.readLock().unlock();
            }
        }

        /**
         * Single thread can write
         * Blocks all readers and other writers
         */
        public void put(K key, V value) {
            lock.writeLock().lock();
            try {
                System.out.println(Thread.currentThread().getName() + " writing: " + key + " = " + value);
                Thread.sleep(100);  // Simulate write operation
                cache.put(key, value);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.writeLock().unlock();
            }
        }

        /**
         * Read the cache size
         */
        public int size() {
            lock.readLock().lock();
            try {
                return cache.size();
            } finally {
                lock.readLock().unlock();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Cache with Read-Write Lock Example ===\n");

        ThreadSafeCache<String, String> cache = new ThreadSafeCache<>();
        CountDownLatch latch = new CountDownLatch(15);

        // Initial data
        System.out.println("Initializing cache...");
        cache.put("key1", "value1");
        cache.put("key2", "value2");
        System.out.println();

        // 10 reader threads (80% of operations are reads)
        System.out.println("Starting 10 reader threads...");
        for (int i = 0; i < 10; i++) {
            final int readerId = i;
            new Thread(() -> {
                for (int j = 0; j < 3; j++) {
                    String key = "key" + ((j % 2) + 1);
                    cache.get(key);
                }
                latch.countDown();
            }, "CacheReader-" + i).start();
        }

        System.out.println("Starting 5 writer threads...");

        // 5 writer threads (less frequent)
        for (int i = 0; i < 5; i++) {
            final int writerId = i;
            new Thread(() -> {
                cache.put("key" + writerId, "value" + writerId);
                latch.countDown();
            }, "CacheWriter-" + i).start();
        }

        // Wait for all threads to complete
        latch.await();
        System.out.println("\nCache size: " + cache.size());
        System.out.println("All operations completed!");
    }
}

