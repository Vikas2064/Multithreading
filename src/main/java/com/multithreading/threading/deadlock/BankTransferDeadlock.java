package com.multithreading.threading.deadlock;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates a classic DEADLOCK scenario in a bank transfer system.
 *
 * CRITICAL INSIGHT: Deadlock happens when:
 * 1. Multiple DIFFERENT locks are acquired
 * 2. Threads acquire them in DIFFERENT orders
 * 3. Creates CIRCULAR WAIT
 *
 * In this example:
 * - We synchronize on the ACCOUNT OBJECTS themselves (from, to)
 * - NOT on a single Bank object
 * - Thread-1: Locks Account-A, then tries to lock Account-B
 * - Thread-2: Locks Account-B, then tries to lock Account-A
 * - This creates circular wait → DEADLOCK
 */
public class BankTransferDeadlock {

    static class BankAccount {
        private int balance;
        private final int accountId;

        public BankAccount(int accountId, int initialBalance) {
            this.accountId = accountId;
            this.balance = initialBalance;
        }

        // NOT synchronized - we manage locking externally using synchronized blocks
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
     * ✗ DEADLOCK PRONE: Multiple locks acquired on different objects in inconsistent order
     *
     * Why deadlock?
     * - Locks are on DIFFERENT objects (from and to BankAccount instances)
     * - Threads don't acquire them in same order
     * - Circular wait possible
     */
    static class DeadlockBank {
        public void transfer(BankAccount from, BankAccount to, int amount) throws InterruptedException {
            System.out.println("[" + Thread.currentThread().getName() + "] Attempting transfer: " +
                from.getAccountId() + " → " + to.getAccountId() + " = " + amount);

            synchronized(from) {
                System.out.println("[" + Thread.currentThread().getName() + "] ✓ Locked source account: " +
                    from.getAccountId());
                Thread.sleep(100);  // Simulate processing time

                System.out.println("[" + Thread.currentThread().getName() + "] Trying to lock destination account: " +
                    to.getAccountId());

                synchronized(to) {
                    System.out.println("[" + Thread.currentThread().getName() + "] ✓ Locked destination account: " +
                        to.getAccountId());
                    from.deduct(amount);
                    to.add(amount);
                    System.out.println("[" + Thread.currentThread().getName() + "] ✓ Transfer completed");
                }
            }
        }
    }

    public static void demonstrateDeadlock() throws InterruptedException {
        BankAccount accountA = new BankAccount(1, 1000);
        BankAccount accountB = new BankAccount(2, 1000);
        DeadlockBank bank = new DeadlockBank();

        System.out.println("=== DEMONSTRATING DEADLOCK IN BANK TRANSFER ===\n");
        System.out.println("Key Point: Deadlock occurs because:");
        System.out.println("  1. We synchronize on DIFFERENT objects (accountA, accountB)");
        System.out.println("  2. Threads acquire locks in OPPOSITE orders");
        System.out.println("  3. This creates CIRCULAR WAIT\n");
        System.out.println("Initial State:");
        System.out.println("  Account-1 balance = " + accountA.getBalance());
        System.out.println("  Account-2 balance = " + accountB.getBalance());
        System.out.println("\nStarting concurrent transfers in opposite directions...\n");

        CountDownLatch latch = new CountDownLatch(2);

        // Thread-1: Transfer from A to B
        // Locks: A first, then B
        Thread thread1 = new Thread(() -> {
            try {
                bank.transfer(accountA, accountB, 100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        }, "Transfer-1(A→B)");

        // Thread-2: Transfer from B to A
        // Locks: B first, then A (OPPOSITE ORDER!)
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

        // Wait for completion with timeout
        boolean completed = latch.await(3, TimeUnit.SECONDS);
        long elapsedTime = System.currentTimeMillis() - startTime;

        System.out.println();
        if (completed) {
            System.out.println("✓ SUCCESS: Transfers completed in " + elapsedTime + "ms");
            System.out.println("  Account-1 final balance = " + accountA.getBalance());
            System.out.println("  Account-2 final balance = " + accountB.getBalance());
        } else {
            System.out.println("✗ DEADLOCK DETECTED!");
            System.out.println("  Transfers did not complete within 3 second timeout");
            System.out.println("  Program is frozen - transfers waiting on each other indefinitely");
            System.out.println("\n  Detailed Explanation:");
            System.out.println("  Timeline of deadlock:");
            System.out.println("  1. Transfer-1 locks Account-A (synchronized(accountA))");
            System.out.println("  2. Transfer-2 locks Account-B (synchronized(accountB))");
            System.out.println("  3. Transfer-1 tries to lock Account-B → BLOCKED (Transfer-2 holds it)");
            System.out.println("  4. Transfer-2 tries to lock Account-A → BLOCKED (Transfer-1 holds it)");
            System.out.println("  5. CIRCULAR WAIT = DEADLOCK!");
            System.out.println("\n  Why this is NOT the same as synchronized method:");
            System.out.println("  - Synchronized method locks 'this' (ONE object)");
            System.out.println("  - This example locks multiple DIFFERENT objects");
            System.out.println("  - Different objects = Multiple locks = Deadlock possible");
        }
    }

    public static void main(String[] args) throws InterruptedException {
        demonstrateDeadlock();
    }
}

