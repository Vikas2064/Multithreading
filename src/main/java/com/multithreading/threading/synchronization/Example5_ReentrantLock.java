package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.TimeUnit;

/**
 * Example 5: REENTRANTLOCK - Explicit, Powerful Lock
 *
 * Advantages over synchronized:
 * - Explicit lock/unlock (more control)
 * - tryLock() with timeout (won't wait forever)
 * - Can interrupt waiting threads
 * - Supports fair lock ordering
 * - More flexibility
 */
class ReentrantLockBankAccount {
    private int balance = 1000;
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * Traditional lock/unlock with explicit control
     */
    public void deposit(int amount) {
        lock.lock();  // Acquire lock
        try {
            int temp = balance;
            Thread.sleep(100);
            temp = temp + amount;
            balance = temp;
            System.out.println(Thread.currentThread().getName() + " deposited $" + amount +
                             ", balance: $" + balance);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            lock.unlock();  // ✅ ALWAYS unlock in finally block
        }
    }

    /**
     * tryLock() - won't block forever
     * Returns true if lock acquired, false if timeout
     */
    public boolean tryDeposit(int amount, long timeoutMillis) {
        try {
            if (lock.tryLock(timeoutMillis, TimeUnit.MILLISECONDS)) {
                try {
                    int temp = balance;
                    Thread.sleep(100);
                    temp = temp + amount;
                    balance = temp;
                    System.out.println(Thread.currentThread().getName() + " deposited $" + amount +
                                     " (via tryLock), balance: $" + balance);
                    return true;
                } finally {
                    lock.unlock();
                }
            } else {
                System.out.println(Thread.currentThread().getName() + " couldn't acquire lock - TIMEOUT!");
                return false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void withdraw(int amount) {
        lock.lock();
        try {
            int temp = balance;
            Thread.sleep(100);
            temp = temp - amount;
            balance = temp;
            System.out.println(Thread.currentThread().getName() + " withdrew $" + amount +
                             ", balance: $" + balance);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            lock.unlock();
        }
    }

    public int getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }
}

/**
 * Test Case: ReentrantLockBankAccount
 *
 * Demonstrates:
 * 1. Explicit lock/unlock control
 * 2. tryLock() with timeout prevents indefinite blocking
 * 3. Try-finally ensures lock is always released
 * 4. Can handle InterruptedException properly
 */
class TestReentrantLock {
    public static void main(String[] args) throws InterruptedException {
        ReentrantLockBankAccount account = new ReentrantLockBankAccount();

        System.out.println("=== Test 1: Normal lock/unlock ===\n");

        Thread t1 = new Thread(() -> {
            account.deposit(100);
        }, "Thread-1");

        Thread t2 = new Thread(() -> {
            account.withdraw(50);
        }, "Thread-2");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("Balance after Test 1: $" + account.getBalance());

        System.out.println("\n=== Test 2: tryLock() with timeout ===\n");

        // Create a thread that holds the lock for 3 seconds
        Thread lockHolder = new Thread(() -> {
            ReentrantLockBankAccount tempAccount = new ReentrantLockBankAccount();
            // This will hold lock for longer, but we're using same account
            account.deposit(1);  // Will hold lock for 100ms
        }, "LockHolder");

        Thread timeoutThread = new Thread(() -> {
            // Try to deposit with 50ms timeout
            boolean success = account.tryDeposit(75, 50);
            if (!success) {
                System.out.println("(Expected: timeout occurred)");
            }
        }, "TimeoutThread");

        lockHolder.start();
        Thread.sleep(10);  // Start timeoutThread while lock is held
        timeoutThread.start();

        lockHolder.join();
        timeoutThread.join();

        System.out.println("\n=== Test 3: Multiple operations ===\n");

        Thread[] threads = new Thread[5];
        for (int i = 0; i < 5; i++) {
            final int threadNum = i;
            threads[i] = new Thread(() -> {
                if (threadNum % 2 == 0) {
                    account.deposit(50);
                } else {
                    account.withdraw(30);
                }
            }, "Worker-" + i);
        }

        for (Thread t : threads) {
            t.start();
        }

        for (Thread t : threads) {
            t.join();
        }

        System.out.println("\n=== RESULTS ===");
        System.out.println("Initial: 1000");
        System.out.println("After Test 1: 1050");
        System.out.println("After Test 2: 1125 (if tryLock succeeded) or 1050 (if timeout)");
        System.out.println("Final Balance: $" + account.getBalance());
        System.out.println("\nAdvantages of ReentrantLock:");
        System.out.println("✓ Explicit control with lock() and unlock()");
        System.out.println("✓ tryLock() with timeout prevents indefinite waiting");
        System.out.println("✓ Can be interrupted (via lockInterruptibly())");
        System.out.println("✓ Support for fair lock ordering");
        System.out.println("✓ More powerful than synchronized keyword");
    }
}


