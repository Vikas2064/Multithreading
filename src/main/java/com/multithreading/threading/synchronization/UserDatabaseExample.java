package com.multithreading.threading.synchronization;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.HashMap;
import java.util.Map;

/**
 * UserDatabaseExample
 * Real-world database scenario with Read-Write locks
 *
 * Simulates:
 * - User lookups (frequent reads)
 * - User creation/updates (infrequent writes)
 * - Typical 80% reads, 20% writes pattern
 */
public class UserDatabaseExample {

    static class User {
        private final String userId;
        private String name;
        private String email;

        public User(String userId, String name, String email) {
            this.userId = userId;
            this.name = name;
            this.email = email;
        }

        @Override
        public String toString() {
            return "User{" + "id='" + userId + "', name='" + name + "', email='" + email + "'}";
        }
    }

    static class UserDatabase {
        private final Map<String, User> users = new HashMap<>();
        private final ReadWriteLock lock = new ReentrantReadWriteLock();

        /**
         * Read operation: Get user details (frequent operation)
         * Multiple threads can call this simultaneously
         */
        public User getUser(String userId) {
            lock.readLock().lock();
            try {
                System.out.println("[READ] " + Thread.currentThread().getName() + " fetching user: " + userId);
                Thread.sleep(50);  // Simulate DB query
                return users.get(userId);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            } finally {
                lock.readLock().unlock();
            }
        }

        /**
         * Read operation: Check if user exists (frequent)
         * Multiple threads can call this simultaneously
         */
        public boolean userExists(String userId) {
            lock.readLock().lock();
            try {
                System.out.println("[READ] " + Thread.currentThread().getName() + " checking user: " + userId);
                Thread.sleep(30);
                return users.containsKey(userId);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            } finally {
                lock.readLock().unlock();
            }
        }

        /**
         * Write operation: Create user (infrequent)
         * Only one thread can execute this at a time
         */
        public void createUser(String userId, String name, String email) {
            lock.writeLock().lock();
            try {
                System.out.println("[WRITE] " + Thread.currentThread().getName() + " creating user: " + userId);
                Thread.sleep(200);  // Simulate DB update
                users.put(userId, new User(userId, name, email));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.writeLock().unlock();
            }
        }

        /**
         * Write operation: Update user (infrequent)
         * Only one thread can execute this at a time
         */
        public void updateUser(String userId, String name, String email) {
            lock.writeLock().lock();
            try {
                System.out.println("[WRITE] " + Thread.currentThread().getName() + " updating user: " + userId);
                Thread.sleep(200);
                if (users.containsKey(userId)) {
                    users.put(userId, new User(userId, name, email));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock.writeLock().unlock();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== User Database with Read-Write Lock ===\n");

        UserDatabase db = new UserDatabase();

        // Initialize with some users
        System.out.println("Initializing database...");
        db.createUser("u1", "Alice", "alice@example.com");
        db.createUser("u2", "Bob", "bob@example.com");
        System.out.println();

        // Simulate real-world scenario: Many readers, few writers
        Thread[] threads = new Thread[20];

        // 15 reader threads (75% of operations)
        System.out.println("Starting 15 reader threads (75% of workload)...");
        for (int i = 0; i < 15; i++) {
            final int readerId = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    String userId = "u" + ((j % 2) + 1);
                    if (db.userExists(userId)) {
                        User user = db.getUser(userId);
                        System.out.println("  └─ Result: " + user);
                    }
                }
            }, "Reader-" + i);
        }

        // 5 writer threads (25% of operations)
        System.out.println("Starting 5 writer threads (25% of workload)...\n");
        for (int i = 0; i < 5; i++) {
            final int writerId = i;
            threads[15 + i] = new Thread(() -> {
                db.createUser("u" + (3 + writerId), "User" + (3 + writerId),
                    "user" + (3 + writerId) + "@example.com");
                db.updateUser("u1", "Alice Updated", "alice.updated@example.com");
            }, "Writer-" + i);
        }

        // Start all threads
        long startTime = System.currentTimeMillis();
        for (Thread t : threads) {
            t.start();
        }

        // Wait for all threads
        for (Thread t : threads) {
            t.join();
        }
        long endTime = System.currentTimeMillis();

        System.out.println("\n" + "=".repeat(50));
        System.out.println("Total execution time: " + (endTime - startTime) + "ms");
        System.out.println("All database operations completed!");
    }
}

