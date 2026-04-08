package com.multithreading.threading.synchronization;

/**
 * Example 1: UNSYNCHRONIZED - Demonstrates Race Condition
 */
class UnsynchronizedBankAccount {
    private int balance = 1000;

    public void deposit(int amount) {
        // Simulate real work happening between read and write
        int temp = balance;
        try {
            Thread.sleep(100);  // Simulate processing delay
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        temp = temp + amount;
        balance = temp;
    }

    public void withdraw(int amount) {
        int temp = balance;
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        temp = temp - amount;
        balance = temp;
    }

    public int getBalance() {
        return balance;
    }
}

/**
 * Test Case: UnsynchronizedBankAccount
 *
 * Expected: balance should remain 1000 (deposit $100, withdraw $100)
 * Actual: balance could be 1100 or 900 (Lost update due to race condition!)
 *
 * Reason:
 * Thread-1 reads 1000, Thread-2 reads 1000 simultaneously
 * Thread-1 calculates 1100, Thread-2 calculates 900
 * Whoever writes last wins - the other operation is lost!
 */
class TestUnsynchronized {
    public static void main(String[] args) throws InterruptedException {
        UnsynchronizedBankAccount account = new UnsynchronizedBankAccount();

        Thread t1 = new Thread(() -> {
            System.out.println("Thread-1: Depositing $100");
            account.deposit(100);
            System.out.println("Thread-1: Done depositing");
        });

        Thread t2 = new Thread(() -> {
            System.out.println("Thread-2: Withdrawing $100");
            account.withdraw(100);
            System.out.println("Thread-2: Done withdrawing");
        });

        t1.start();
        t2.start();

        t1.join();  // Wait for both threads
        t2.join();

        System.out.println("\n=== RESULTS ===");
        System.out.println("Expected: 1000");
        System.out.println("Actual: " + account.getBalance());
        System.out.println("Race Condition Detected: " + (account.getBalance() != 1000));
    }
}


