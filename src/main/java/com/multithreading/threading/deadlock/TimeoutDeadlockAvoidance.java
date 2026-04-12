package com.multithreading.threading.deadlock;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.CountDownLatch;

/**
 * Demonstrates DEADLOCK AVOIDANCE using timeout-based lock acquisition.
 *
 * Strategy: Use tryLock() with timeout instead of blocking lock()
 *
 * Benefits:
 * - If timeout expires, thread backs off and retries
 * - Prevents indefinite waiting
 * - Allows graceful degradation
 * - Enables exponential backoff and retry mechanisms
 */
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

    /**
     * ✓ DEADLOCK SAFE: Timeout-based lock acquisition
     *
     * Strategy:
     * 1. Try to acquire first lock with timeout
     * 2. If timeout, release any held locks and back off
     * 3. Retry with exponential backoff
     * 4. Give up after MAX_RETRIES
     */
    static class TimeoutBank {
        private static final int MAX_RETRIES = 5;
        private static final long LOCK_TIMEOUT_MS = 500;

        public boolean transfer(Account from, Account to, int amount) throws InterruptedException {
            for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
                System.out.println("[" + Thread.currentThread().getName() +
                    "] Attempt " + (attempt + 1) + "/" + MAX_RETRIES +
                    ": Transfer " + amount + " from Account-" + from.getAccountId() +
                    " to Account-" + to.getAccountId());

                // Try to acquire first lock
                if (!from.getLock().tryLock(LOCK_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                    System.out.println("[" + Thread.currentThread().getName() +
                        "] ⏳ Failed to acquire source lock, backing off...");

                    // Exponential backoff
                    long backoffTime = 50 * (long)Math.pow(2, attempt);
                    Thread.sleep(backoffTime);
                    continue;
                }

                try {
                    System.out.println("[" + Thread.currentThread().getName() +
                        "] ✓ Locked account-" + from.getAccountId());

                    // Try to acquire second lock
                    if (!to.getLock().tryLock(LOCK_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                        System.out.println("[" + Thread.currentThread().getName() +
                            "] ⏳ Failed to acquire destination lock, backing off...");

                        // Exponential backoff
                        long backoffTime = 50 * (long)Math.pow(2, attempt);
                        Thread.sleep(backoffTime);
                        continue;
                    }

                    try {
                        System.out.println("[" + Thread.currentThread().getName() +
                            "] ✓ Locked account-" + to.getAccountId());

                        // Perform transfer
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
        System.out.println("Strategy: Use tryLock() with timeout and exponential backoff\n");
        System.out.println("Initial State:");
        System.out.println("  Account-1 balance = " + accountA.getBalance());
        System.out.println("  Account-2 balance = " + accountB.getBalance());
        System.out.println("\nStarting concurrent transfers in opposite directions...\n");

        CountDownLatch latch = new CountDownLatch(2);

        // Thread-1: Transfer from A to B
        Thread thread1 = new Thread(() -> {
            try {
                boolean success = bank.transfer(accountA, accountB, 100);
                if (!success) {
                    System.out.println("[" + Thread.currentThread().getName() + "] Transfer failed");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-1(A→B)");

        // Thread-2: Transfer from B to A
        Thread thread2 = new Thread(() -> {
            try {
                boolean success = bank.transfer(accountB, accountA, 100);
                if (!success) {
                    System.out.println("[" + Thread.currentThread().getName() + "] Transfer failed");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-2(B→A)");

        long startTime = System.currentTimeMillis();
        thread1.start();
        thread2.start();

        boolean completed = latch.await(20, TimeUnit.SECONDS);
        long elapsedTime = System.currentTimeMillis() - startTime;

        System.out.println();
        if (completed) {
            System.out.println("✓ SUCCESS: Transfers completed in " + elapsedTime + "ms");
            System.out.println("  Account-1 final balance = " + accountA.getBalance());
            System.out.println("  Account-2 final balance = " + accountB.getBalance());
            System.out.println("\nHow timeout avoidance works:");
            System.out.println("  1. Thread tries to acquire lock with 500ms timeout");
            System.out.println("  2. If timeout, thread releases held locks and backs off");
            System.out.println("  3. Backoff increases exponentially: 50ms, 100ms, 200ms, 400ms, 800ms");
            System.out.println("  4. Random backoff breaks the deadlock cycle");
            System.out.println("  5. Eventually one thread succeeds");
        } else {
            System.out.println("✗ Transfers timed out after " + elapsedTime + "ms");
        }
    }

    public static void main(String[] args) throws InterruptedException {
        demonstrateTimeoutAvoidance();
    }
}

