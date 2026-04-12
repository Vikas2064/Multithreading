package com.multithreading.threading.deadlock;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates DEADLOCK PREVENTION using ordered lock acquisition.
 *
 * Solution: Always acquire locks in the same order (by account ID)
 *
 * This prevents circular wait condition:
 * - Thread-1: Always locks Account-1 first, then Account-2
 * - Thread-2: Also locks Account-1 first, then Account-2
 * - No circular dependencies = NO DEADLOCK
 */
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

    /**
     * ✓ DEADLOCK SAFE: Ordered lock acquisition
     *
     * Strategy: Always lock accounts in ascending order by ID
     * This ensures all threads acquire locks in the same order,
     * preventing circular wait.
     */
    static class SafeBank {
        public void transfer(BankAccount from, BankAccount to, int amount) throws InterruptedException {
            System.out.println("[" + Thread.currentThread().getName() + "] Attempting transfer: " +
                from.getAccountId() + " → " + to.getAccountId() + " = " + amount);

            // Always lock in ascending order of account ID
            BankAccount first = from.getAccountId() < to.getAccountId() ? from : to;
            BankAccount second = from.getAccountId() < to.getAccountId() ? to : from;

            synchronized(first) {
                System.out.println("[" + Thread.currentThread().getName() + "] ✓ Locked account: " +
                    first.getAccountId());
                Thread.sleep(50);  // Simulate processing

                synchronized(second) {
                    System.out.println("[" + Thread.currentThread().getName() + "] ✓ Locked account: " +
                        second.getAccountId());

                    // Perform transfer with correct direction
                    if (from.equals(first)) {
                        from.deduct(amount);
                        to.add(amount);
                    } else {
                        to.add(amount);
                        from.deduct(amount);
                    }

                    System.out.println("[" + Thread.currentThread().getName() + "] ✓ Transfer completed");
                }
            }
        }
    }

    public static void demonstratePrevention() throws InterruptedException {
        BankAccount accountA = new BankAccount(1, 1000);
        BankAccount accountB = new BankAccount(2, 1000);
        SafeBank bank = new SafeBank();

        System.out.println("=== DEMONSTRATING DEADLOCK PREVENTION ===\n");
        System.out.println("Strategy: Always acquire locks in ascending order of account ID\n");
        System.out.println("Initial State:");
        System.out.println("  Account-1 balance = " + accountA.getBalance());
        System.out.println("  Account-2 balance = " + accountB.getBalance());
        System.out.println("\nStarting concurrent transfers in opposite directions...\n");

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
        }, "Transfer-1(A→B)");

        // Thread-2: Transfer from B to A (opposite direction)
        Thread thread2 = new Thread(() -> {
            try {
                bank.transfer(accountB, accountA, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-2(B→A)");

        long startTime = System.currentTimeMillis();
        thread1.start();
        thread2.start();

        boolean completed = latch.await(5, TimeUnit.SECONDS);
        long elapsedTime = System.currentTimeMillis() - startTime;

        System.out.println();
        if (completed) {
            System.out.println("✓ SUCCESS: All transfers completed in " + elapsedTime + "ms");
            System.out.println("  Account-1 final balance = " + accountA.getBalance());
            System.out.println("  Account-2 final balance = " + accountB.getBalance());
            System.out.println("\nWhy no deadlock?");
            System.out.println("  - Transfer-1: Locks Account-1 first (ID=1), then Account-2 (ID=2)");
            System.out.println("  - Transfer-2: Also locks Account-1 first (ID=1), then Account-2 (ID=2)");
            System.out.println("  - Both threads use same lock order → No circular wait → NO DEADLOCK");
        } else {
            System.out.println("✗ Transfer timeout");
        }
    }

    public static void main(String[] args) throws InterruptedException {
        demonstratePrevention();
    }
}

