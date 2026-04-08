package com.multithreading.threading.synchronization;

/**
 * Example 3: SYNCHRONIZED BLOCK - Fine-grained Synchronization
 *
 * Benefits over synchronized method:
 * - Only critical section is locked
 * - Other operations can run in parallel
 * - Better performance and throughput
 */
class SynchronizedBlockBankAccount {
    private int balance = 1000;

    public void deposit(int amount) {
        // Non-critical work (no lock needed)
        System.out.println(Thread.currentThread().getName() + " starting deposit of $" + amount);

        try {
            Thread.sleep(50);  // Simulate non-critical work
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        // ✅ CRITICAL SECTION - only this part needs synchronization
        synchronized(this) {
            int temp = balance;
            try {
                Thread.sleep(100);  // Simulate critical work
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            temp = temp + amount;
            balance = temp;
        }

        // Non-critical work after critical section
        try {
            Thread.sleep(50);  // Simulate post-work
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println(Thread.currentThread().getName() + " completed deposit, new balance: $" + balance);
    }

    public void withdraw(int amount) {
        System.out.println(Thread.currentThread().getName() + " starting withdrawal of $" + amount);

        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        // ✅ CRITICAL SECTION
        synchronized(this) {
            int temp = balance;
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            temp = temp - amount;
            balance = temp;
        }

        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println(Thread.currentThread().getName() + " completed withdrawal, new balance: $" + balance);
    }

    public synchronized int getBalance() {
        return balance;
    }
}

/**
 * Test Case: SynchronizedBlockBankAccount
 *
 * Demonstrates:
 * 1. Only critical section (balance modification) is synchronized
 * 2. Non-critical work (pre and post processing) runs in parallel
 * 3. Better concurrency than synchronizing entire method
 * 4. Result is still thread-safe
 */
class TestSynchronizedBlock {
    public static void main(String[] args) throws InterruptedException {
        SynchronizedBlockBankAccount account = new SynchronizedBlockBankAccount();

        System.out.println("Initial balance: $" + account.getBalance());
        System.out.println("\n=== Starting concurrent operations ===\n");

        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 3; i++) {
                account.deposit(50);
            }
        }, "Thread-Depositor");

        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 3; i++) {
                account.withdraw(30);
            }
        }, "Thread-Withdrawer");

        Thread t3 = new Thread(() -> {
            for (int i = 0; i < 3; i++) {
                account.deposit(20);
            }
        }, "Thread-AnotherDepositor");

        long startTime = System.currentTimeMillis();

        t1.start();
        t2.start();
        t3.start();

        t1.join();
        t2.join();
        t3.join();

        long endTime = System.currentTimeMillis();

        System.out.println("\n=== RESULTS ===");
        System.out.println("Initial: 1000");
        System.out.println("Deposits: (50+50+50) + (20+20+20) = 210");
        System.out.println("Withdrawals: (30+30+30) = 90");
        System.out.println("Expected final: 1000 + 210 - 90 = 1120");
        System.out.println("Actual final: $" + account.getBalance());
        System.out.println("Correct: " + (account.getBalance() == 1120));
        System.out.println("Time taken: " + (endTime - startTime) + "ms");
        System.out.println("\nAdvantage: Faster than synchronized method (non-critical code runs in parallel)");
    }
}


