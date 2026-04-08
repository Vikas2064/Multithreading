package com.multithreading.threading.synchronization;

/**
 * BONUS EXAMPLE: Complete Real-World Scenario
 *
 * Scenario: Bank System with multiple accounts, transfers, and transactions
 * Demonstrates: All synchronization concepts in one practical example
 */

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.*;

/**
 * Real-world scenario: Bank Account Transfer System
 */
class BankTransactionSystem {

    /**
     * Account with proper synchronization
     */
    public static class BankAccount {
        private final String accountNumber;
        private long balance;
        private final ReentrantLock lock = new ReentrantLock();
        private final BlockingQueue<String> transactionLog = new LinkedBlockingQueue<>();
        private final AtomicInteger transactionCount = new AtomicInteger(0);

        public BankAccount(String accountNumber, long initialBalance) {
            this.accountNumber = accountNumber;
            this.balance = initialBalance;
        }

        /**
         * Deposit money - synchronized for thread safety
         */
        public void deposit(long amount) {
            lock.lock();
            try {
                if (amount <= 0) {
                    throw new IllegalArgumentException("Amount must be positive");
                }

                long oldBalance = balance;
                balance += amount;

                recordTransaction("DEPOSIT", amount, oldBalance, balance);
                transactionCount.incrementAndGet();

            } finally {
                lock.unlock();
            }
        }

        /**
         * Withdraw money - with timeout handling
         */
        public boolean withdraw(long amount) {
            try {
                // Try to acquire lock with 1 second timeout
                if (!lock.tryLock(1, TimeUnit.SECONDS)) {
                    System.out.println("Could not withdraw - account locked (timeout)");
                    return false;
                }

                try {
                    if (amount <= 0) {
                        throw new IllegalArgumentException("Amount must be positive");
                    }

                    if (balance < amount) {
                        System.out.println("Insufficient funds in " + accountNumber);
                        return false;
                    }

                    long oldBalance = balance;
                    balance -= amount;

                    recordTransaction("WITHDRAW", amount, oldBalance, balance);
                    transactionCount.incrementAndGet();

                    return true;
                } finally {
                    lock.unlock();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        /**
         * Transfer to another account (demonstrates potential deadlock!)
         */
        public boolean transfer(BankAccount destination, long amount) {
            // ✅ DEADLOCK PREVENTION: Always acquire locks in consistent order
            // Use account number comparison to determine order
            BankAccount first, second;

            if (this.accountNumber.compareTo(destination.accountNumber) < 0) {
                first = this;
                second = destination;
            } else {
                first = destination;
                second = this;
            }

            // Acquire locks in consistent order
            first.lock.lock();
            try {
                second.lock.lock();
                try {
                    if (amount <= 0) {
                        throw new IllegalArgumentException("Amount must be positive");
                    }

                    if (this.balance < amount) {
                        System.out.println("Insufficient funds for transfer from " + this.accountNumber);
                        return false;
                    }

                    // Perform transfer
                    this.balance -= amount;
                    destination.balance += amount;

                    recordTransaction("TRANSFER_OUT", amount, this.balance + amount, this.balance);
                    destination.recordTransaction("TRANSFER_IN", amount, destination.balance - amount, destination.balance);

                    transactionCount.incrementAndGet();
                    destination.transactionCount.incrementAndGet();

                    return true;
                } finally {
                    second.lock.unlock();
                }
            } finally {
                first.lock.unlock();
            }
        }

        /**
         * Get balance - synchronized read
         */
        public long getBalance() {
            lock.lock();
            try {
                return balance;
            } finally {
                lock.unlock();
            }
        }

        /**
         * Record transaction in log
         */
        private void recordTransaction(String type, long amount, long oldBalance, long newBalance) {
            String transaction = String.format(
                "[%s] %s: $%d (%.2f → %.2f)",
                Thread.currentThread().getName(),
                type,
                amount,
                oldBalance / 100.0,
                newBalance / 100.0
            );
            try {
                transactionLog.put(transaction);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        public String getAccountNumber() {
            return accountNumber;
        }

        public int getTransactionCount() {
            return transactionCount.get();
        }

        public void printTransactionLog() {
            System.out.println("\n=== Transaction Log for " + accountNumber + " ===");
            for (String transaction : transactionLog) {
                System.out.println(transaction);
            }
            System.out.println("Total transactions: " + transactionCount.get());
        }
    }

    /**
     * Test the complete bank system
     */
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Bank Transaction System - Synchronization Demo ===\n");

        // Create accounts
        BankAccount account1 = new BankAccount("ACC-001", 100_000);  // $1000
        BankAccount account2 = new BankAccount("ACC-002", 100_000);  // $1000
        BankAccount account3 = new BankAccount("ACC-003", 50_000);   // $500

        System.out.println("Initial Balances:");
        System.out.println("Account 1: $" + account1.getBalance() / 100.0);
        System.out.println("Account 2: $" + account2.getBalance() / 100.0);
        System.out.println("Account 3: $" + account3.getBalance() / 100.0);

        // Create thread pool for concurrent operations
        ExecutorService executor = Executors.newFixedThreadPool(6);

        System.out.println("\n=== Executing Concurrent Operations ===\n");

        // Deposit operations
        executor.submit(() -> {
            try {
                for (int i = 0; i < 5; i++) {
                    account1.deposit(10_000);  // Deposit $100
                    Thread.sleep(50);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Withdraw operations
        executor.submit(() -> {
            try {
                for (int i = 0; i < 3; i++) {
                    account1.withdraw(5_000);  // Withdraw $50
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Transfer operations (tests deadlock prevention with lock ordering)
        executor.submit(() -> {
            try {
                for (int i = 0; i < 3; i++) {
                    boolean success = account1.transfer(account2, 15_000);  // Transfer $150
                    System.out.println("Transfer 1→2: " + (success ? "SUCCESS" : "FAILED"));
                    Thread.sleep(150);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        executor.submit(() -> {
            try {
                for (int i = 0; i < 3; i++) {
                    boolean success = account2.transfer(account1, 10_000);  // Transfer $100
                    System.out.println("Transfer 2→1: " + (success ? "SUCCESS" : "FAILED"));
                    Thread.sleep(150);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Concurrent deposits
        executor.submit(() -> {
            try {
                for (int i = 0; i < 4; i++) {
                    account3.deposit(5_000);  // Deposit $50
                    Thread.sleep(75);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Concurrent withdrawals with timeout
        executor.submit(() -> {
            try {
                for (int i = 0; i < 4; i++) {
                    boolean success = account3.withdraw(8_000);  // Try to withdraw $80
                    System.out.println("Withdraw from Account 3: " + (success ? "SUCCESS" : "FAILED"));
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Wait for all operations to complete
        executor.shutdown();
        boolean completed = executor.awaitTermination(30, TimeUnit.SECONDS);

        System.out.println("\n\n=== Final Results ===");
        System.out.println("All operations " + (completed ? "completed successfully" : "TIMEOUT"));

        System.out.println("\nFinal Balances:");
        System.out.println("Account 1: $" + account1.getBalance() / 100.0);
        System.out.println("Account 2: $" + account2.getBalance() / 100.0);
        System.out.println("Account 3: $" + account3.getBalance() / 100.0);

        // Print transaction logs
        account1.printTransactionLog();
        account2.printTransactionLog();
        account3.printTransactionLog();

        System.out.println("\n=== Summary ===");
        System.out.println("✓ All transactions completed without race conditions");
        System.out.println("✓ Deadlock prevention using consistent lock ordering");
        System.out.println("✓ Timeout handling prevents indefinite blocking");
        System.out.println("✓ Atomic transaction counters track operations");
        System.out.println("✓ Blocking queue maintains transaction log");
        System.out.println("\nThis demonstrates real-world synchronization usage!");
    }
}

/**
 * Additional Example: Load Balancer with Thread Pool
 *
 * Shows how synchronization is used in real production systems
 */
class LoadBalancerExample {

    private static class Request {
        final int id;
        final long timestamp;

        Request(int id) {
            this.id = id;
            this.timestamp = System.currentTimeMillis();
        }
    }

    private static class LoadBalancer {
        private final BlockingQueue<Request> queue = new LinkedBlockingQueue<>(100);
        private final AtomicInteger processedCount = new AtomicInteger(0);
        private final AtomicInteger totalWaitTime = new AtomicInteger(0);
        private volatile boolean running = true;

        public void submit(Request request) throws InterruptedException {
            queue.put(request);  // Blocks if queue is full
        }

        public void processRequests(int threadId, int requestsToProcess) {
            for (int i = 0; i < requestsToProcess; i++) {
                try {
                    Request request = queue.take();  // Blocks if queue is empty

                    long waitTime = System.currentTimeMillis() - request.timestamp;
                    totalWaitTime.addAndGet((int)waitTime);

                    // Simulate processing
                    Thread.sleep(50);

                    processedCount.incrementAndGet();

                    System.out.println("Thread-" + threadId + " processed Request-" + request.id +
                                     " (waited " + waitTime + "ms)");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        public void shutdown() {
            running = false;
        }

        public int getProcessedCount() {
            return processedCount.get();
        }

        public int getAverageWaitTime() {
            int count = processedCount.get();
            return count > 0 ? totalWaitTime.get() / count : 0;
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("\n=== Load Balancer with Thread Pool ===\n");

        LoadBalancer balancer = new LoadBalancer();
        ExecutorService executor = Executors.newFixedThreadPool(3);

        // Producer thread
        new Thread(() -> {
            try {
                for (int i = 0; i < 15; i++) {
                    balancer.submit(new Request(i));
                    System.out.println("Submitted Request-" + i);
                    Thread.sleep(200);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();

        // Consumer threads
        for (int i = 0; i < 3; i++) {
            final int threadId = i;
            executor.submit(() -> balancer.processRequests(threadId, 5));
        }

        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);

        System.out.println("\n=== Load Balancer Statistics ===");
        System.out.println("Requests processed: " + balancer.getProcessedCount());
        System.out.println("Average wait time: " + balancer.getAverageWaitTime() + "ms");
        System.out.println("✓ Thread-safe queue ensured no request was lost");
    }
}




