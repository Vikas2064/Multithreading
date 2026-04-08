package com.multithreading.threading.synchronization;

/**
 * Example 2: SYNCHRONIZED METHOD - Basic Synchronization
 */
class SynchronizedMethodBankAccount {
    private int balance = 1000;

    // ✅ Synchronized method - only one thread can execute at a time
    public synchronized void deposit(int amount) {
        // Only ONE thread can execute this method at a time
        // Thread acquires lock on 'this' object before entering

        int temp = balance;
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        temp = temp + amount;
        balance = temp;

        System.out.println(Thread.currentThread().getName() + " deposited $" + amount +
                         ", new balance: $" + balance);
    }

    public synchronized void withdraw(int amount) {
        int temp = balance;
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        temp = temp - amount;
        balance = temp;

        System.out.println(Thread.currentThread().getName() + " withdrew $" + amount +
                         ", new balance: $" + balance);
    }

    public synchronized int getBalance() {
        return balance;
    }
}

/**
 * Test Case: SynchronizedMethodBankAccount
 *
 * Expected: balance = 1000 (deposit $100, withdraw $100)
 * Actual: balance = 1000 ✅ (No race condition!)
 *
 * How it works:
 * 1. Thread-1 tries to enter deposit() - acquires LOCK on account object
 * 2. Thread-2 tries to enter withdraw() - BLOCKED (waiting for lock)
 * 3. Thread-1 completes deposit, releases lock
 * 4. Thread-2 acquires lock, executes withdraw
 * 5. Thread-2 releases lock
 * Result: Operations happen sequentially, no race condition!
 */
class TestSynchronizedMethod {
    public static void main(String[] args) throws InterruptedException {
        SynchronizedMethodBankAccount account = new SynchronizedMethodBankAccount();

        Thread t1 = new Thread(() -> {
            System.out.println("Thread-1: Attempting deposit...");
            account.deposit(100);
        }, "Depositor");

        Thread t2 = new Thread(() -> {
            System.out.println("Thread-2: Attempting withdraw...");
            account.withdraw(100);
        }, "Withdrawer");

        long startTime = System.currentTimeMillis();

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        long endTime = System.currentTimeMillis();

        System.out.println("\n=== RESULTS ===");
        System.out.println("Expected: 1000");
        System.out.println("Actual: " + account.getBalance());
        System.out.println("Race Condition: " + (account.getBalance() != 1000));
        System.out.println("Time taken: " + (endTime - startTime) + "ms (note: >200ms due to sequential execution)");
        System.out.println("\nNote: Operations are sequential because they're synchronized!");
    }
}


