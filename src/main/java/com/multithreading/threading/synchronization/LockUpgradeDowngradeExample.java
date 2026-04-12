package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * LockUpgradeDowngradeExample
 * Demonstrates correct and incorrect patterns for upgrading/downgrading locks
 *
 * Key Points:
 * ❌ CANNOT upgrade read lock to write lock (DEADLOCK!)
 * ✓ CAN downgrade write lock to read lock (acquire read first)
 */
public class LockUpgradeDowngradeExample {

    static class IncorrectUpgrade {
        // ❌ WRONG: This will DEADLOCK
        private final ReadWriteLock lock = new ReentrantReadWriteLock();
        private String data = "initial";

        public void incorrectUpgrade() {
            lock.readLock().lock();
            try {
                // Try to upgrade read lock to write lock
                lock.writeLock().lock();  // DEADLOCK! Thread holds read lock, tries to get write lock
                try {
                    data = "modified";
                } finally {
                    lock.writeLock().unlock();
                }
            } finally {
                lock.readLock().unlock();
            }
        }
    }

    static class CorrectUpgrade {
        // ✓ CORRECT: Release read lock first, then acquire write lock
        private final ReadWriteLock lock = new ReentrantReadWriteLock();
        private String data = "initial";

        public void correctUpgrade() {
            lock.readLock().lock();
            try {
                // Read with read lock
                String currentValue = data;
                System.out.println("Read value: " + currentValue);
            } finally {
                lock.readLock().unlock();
            }

            // Release read lock, then acquire write lock
            lock.writeLock().lock();
            try {
                // Write with write lock
                data = "modified";
                System.out.println("Modified value: " + data);
            } finally {
                lock.writeLock().unlock();
            }
        }
    }

    static class CorrectDowngrade {
        // ✓ CORRECT: Acquire write lock, then downgrade to read lock
        private final ReadWriteLock lock = new ReentrantReadWriteLock();
        private String data = "initial";

        public void downgradeWriteToRead() {
            lock.writeLock().lock();
            try {
                // Modify data with write lock
                data = "modified";
                System.out.println("Modified: " + data);

                // Downgrade: Acquire read lock while holding write lock
                lock.readLock().lock();
                try {
                    // Now release write lock but keep read lock
                    // This is safe because we hold read lock
                    lock.writeLock().unlock();

                    // Do read operations with read lock
                    System.out.println("Read downgraded: " + data);

                } finally {
                    lock.readLock().unlock();
                }
            } catch (Exception e) {
                lock.writeLock().unlock();
                throw e;
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Lock Upgrade/Downgrade Patterns ===\n");

        System.out.println("❌ INCORRECT UPGRADE (Will DEADLOCK)");
        System.out.println("Trying to upgrade read lock to write lock...");
        System.out.println("Skipped - causes deadlock\n");
        // Don't run this - it will deadlock
        // new IncorrectUpgrade().incorrectUpgrade();

        System.out.println("✓ CORRECT UPGRADE");
        System.out.println("Release read lock, then acquire write lock...");
        new CorrectUpgrade().correctUpgrade();

        System.out.println("\n✓ CORRECT DOWNGRADE");
        System.out.println("Acquire read lock while holding write lock, then release write lock...");
        new CorrectDowngrade().downgradeWriteToRead();
    }
}

