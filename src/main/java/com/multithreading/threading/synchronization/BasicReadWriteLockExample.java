package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * BasicReadWriteLockExample
 * Demonstrates basic Read-Write Lock usage with multiple readers and writers
 *
 * Key Points:
 * - Multiple threads can read simultaneously
 * - Only one thread can write at a time
 * - Readers and writers block each other
 */
public class BasicReadWriteLockExample {

    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private int sharedData = 0;

    /**
     * Read operation - can be executed by multiple threads simultaneously
     * Multiple readers can enter this method at the same time
     */
    public int readData() {
        rwLock.readLock().lock();
        try {
            System.out.println(Thread.currentThread().getName() + " reading: " + sharedData);
            Thread.sleep(100);  // Simulate read operation
            return sharedData;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            rwLock.readLock().unlock();
        }
        return -1;
    }

    /**
     * Write operation - exclusive access, only one thread at a time
     * This blocks all readers and other writers
     */
    public void writeData(int value) {
        rwLock.writeLock().lock();
        try {
            System.out.println(Thread.currentThread().getName() + " writing: " + value);
            Thread.sleep(100);  // Simulate write operation
            sharedData = value;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        BasicReadWriteLockExample example = new BasicReadWriteLockExample();

        System.out.println("=== Basic Read-Write Lock Example ===\n");

        // Start 5 reader threads
        System.out.println("Starting 5 reader threads...");
        for (int i = 0; i < 5; i++) {
            final int readerId = i;
            new Thread(() -> {
                for (int j = 0; j < 3; j++) {
                    example.readData();
                }
            }, "Reader-" + i).start();
        }

        // Give readers time to start
        Thread.sleep(500);

        // Start 2 writer threads
        System.out.println("\nStarting 2 writer threads...");
        for (int i = 0; i < 2; i++) {
            final int writerId = i;
            new Thread(() -> {
                for (int j = 0; j < 2; j++) {
                    example.writeData(writerId * 10 + j);
                }
            }, "Writer-" + i).start();
        }

        // Wait for threads to complete
        Thread.sleep(5000);
        System.out.println("\nFinal value: " + example.sharedData);
    }
}

