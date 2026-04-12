package com.multithreading.threading.deadlock;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Classic "Dining Philosophers Problem" - A study of deadlock and concurrency.
 *
 * Problem:
 * - N philosophers sit around a circular table
 * - Between each two philosophers is one fork
 * - Each philosopher needs 2 forks to eat
 * - Philosophers can only use forks adjacent to them
 *
 * Naive Solution (DEADLOCK PRONE):
 * - Each philosopher picks up left fork, then right fork
 * - If all pick left fork simultaneously → DEADLOCK
 *   (everyone holds left fork, waits for right fork)
 *
 * Solution 1: Ordered Lock Acquisition
 * - Always pick lower-numbered fork first
 * - Prevents circular wait
 *
 * Solution 2: One philosopher picks in opposite order
 * - Breaks the cycle
 *
 * Solution 3: Limit concurrent diners
 * - Only 4 of 5 philosophers can dine simultaneously
 */
public class DiningPhilosophers {

    static class Fork {
        private final int forkId;

        public Fork(int forkId) {
            this.forkId = forkId;
        }

        public int getId() {
            return forkId;
        }
    }

    /**
     * ✗ NAIVE SOLUTION: DEADLOCK PRONE
     *
     * Each philosopher picks up left fork, then right fork in sequence.
     * If all pick left fork at same time, circular wait occurs.
     */
    static class NaivePhilosopher implements Runnable {
        private final int philosopherId;
        private final Fork leftFork;
        private final Fork rightFork;
        private final AtomicInteger mealCount;
        private final int mealsToEat;

        public NaivePhilosopher(int id, Fork leftFork, Fork rightFork, AtomicInteger mealCount, int mealsToEat) {
            this.philosopherId = id;
            this.leftFork = leftFork;
            this.rightFork = rightFork;
            this.mealCount = mealCount;
            this.mealsToEat = mealsToEat;
        }

        @Override
        public void run() {
            for (int i = 0; i < mealsToEat; i++) {
                think();

                synchronized(leftFork) {
                    System.out.println("[Philosopher-" + philosopherId + "] Picked left fork-" + leftFork.getId());

                    try {
                        Thread.sleep(50);  // Think while holding fork
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }

                    synchronized(rightFork) {
                        System.out.println("[Philosopher-" + philosopherId + "] Picked right fork-" +
                            rightFork.getId() + " - NOW EATING");

                        try {
                            Thread.sleep(100);  // Eat
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }

                        System.out.println("[Philosopher-" + philosopherId + "] Finished eating");
                        mealCount.incrementAndGet();
                    }
                }
            }
        }

        private void think() {
            System.out.println("[Philosopher-" + philosopherId + "] Thinking");
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * ✓ SAFE SOLUTION: ORDERED LOCK ACQUISITION
     *
     * Always pick lower-numbered fork first (by fork ID).
     * This ensures circular wait cannot occur.
     */
    static class SmartPhilosopher implements Runnable {
        private final int philosopherId;
        private final Fork leftFork;
        private final Fork rightFork;
        private final AtomicInteger mealCount;
        private final int mealsToEat;

        public SmartPhilosopher(int id, Fork leftFork, Fork rightFork, AtomicInteger mealCount, int mealsToEat) {
            this.philosopherId = id;
            this.leftFork = leftFork;
            this.rightFork = rightFork;
            this.mealCount = mealCount;
            this.mealsToEat = mealsToEat;
        }

        @Override
        public void run() {
            for (int i = 0; i < mealsToEat; i++) {
                think();

                // Always pick lower ID fork first - prevents circular wait
                Fork firstFork = leftFork.getId() < rightFork.getId() ? leftFork : rightFork;
                Fork secondFork = leftFork.getId() < rightFork.getId() ? rightFork : leftFork;

                synchronized(firstFork) {
                    System.out.println("[Philosopher-" + philosopherId + "] Picked fork-" + firstFork.getId());

                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }

                    synchronized(secondFork) {
                        System.out.println("[Philosopher-" + philosopherId + "] Picked fork-" +
                            secondFork.getId() + " - NOW EATING");

                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }

                        System.out.println("[Philosopher-" + philosopherId + "] Finished eating");
                        mealCount.incrementAndGet();
                    }
                }
            }
        }

        private void think() {
            System.out.println("[Philosopher-" + philosopherId + "] Thinking");
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static void demonstrateNaive() throws InterruptedException {
        System.out.println("=== NAIVE SOLUTION (DEADLOCK PRONE) ===\n");
        System.out.println("Problem: Each philosopher picks up left fork, then right fork");
        System.out.println("If all pick left fork at same time → CIRCULAR WAIT → DEADLOCK\n");

        Fork[] forks = new Fork[5];
        for (int i = 0; i < 5; i++) {
            forks[i] = new Fork(i);
        }

        Thread[] philosophers = new Thread[5];
        AtomicInteger mealCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(5);

        for (int i = 0; i < 5; i++) {
            final int id = i;
            philosophers[i] = new Thread(() -> {
                try {
                    new NaivePhilosopher(id, forks[id], forks[(id + 1) % 5], mealCount, 2).run();
                } finally {
                    latch.countDown();
                }
            }, "Philosopher-" + i);
            philosophers[i].start();
        }

        long startTime = System.currentTimeMillis();
        boolean completed = latch.await(3, java.util.concurrent.TimeUnit.SECONDS);
        long elapsedTime = System.currentTimeMillis() - startTime;

        if (completed) {
            System.out.println("\n✓ All philosophers finished eating!");
            System.out.println("  Total meals eaten: " + mealCount.get());
        } else {
            System.out.println("\n✗ DEADLOCK DETECTED - Philosophers stuck!");
            System.out.println("  Total meals eaten: " + mealCount.get() + " (incomplete)");
            System.out.println("  Elapsed time: " + elapsedTime + "ms (timed out)");
            System.out.println("\n  Why deadlock occurred:");
            System.out.println("  - Philosopher-0 holds fork-0, waits for fork-1");
            System.out.println("  - Philosopher-1 holds fork-1, waits for fork-2");
            System.out.println("  - Philosopher-2 holds fork-2, waits for fork-3");
            System.out.println("  - Philosopher-3 holds fork-3, waits for fork-4");
            System.out.println("  - Philosopher-4 holds fork-4, waits for fork-0 ← CIRCULAR!");

            // Interrupt stuck threads
            for (Thread p : philosophers) {
                p.interrupt();
            }
        }
    }

    public static void demonstrateSmart() throws InterruptedException {
        System.out.println("\n=== SMART SOLUTION (DEADLOCK SAFE) ===\n");
        System.out.println("Solution: Always pick lower-numbered fork first");
        System.out.println("This ensures all philosophers pick forks in same relative order\n");

        Fork[] forks = new Fork[5];
        for (int i = 0; i < 5; i++) {
            forks[i] = new Fork(i);
        }

        Thread[] philosophers = new Thread[5];
        AtomicInteger mealCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(5);

        for (int i = 0; i < 5; i++) {
            final int id = i;
            philosophers[i] = new Thread(() -> {
                try {
                    new SmartPhilosopher(id, forks[id], forks[(id + 1) % 5], mealCount, 2).run();
                } finally {
                    latch.countDown();
                }
            }, "Philosopher-" + i);
            philosophers[i].start();
        }

        long startTime = System.currentTimeMillis();
        boolean completed = latch.await(5, java.util.concurrent.TimeUnit.SECONDS);
        long elapsedTime = System.currentTimeMillis() - startTime;

        if (completed) {
            System.out.println("\n✓ All philosophers finished eating successfully!");
            System.out.println("  Total meals eaten: " + mealCount.get());
            System.out.println("  Elapsed time: " + elapsedTime + "ms");
            System.out.println("\n  Why no deadlock:");
            System.out.println("  - Philosopher-0: Pick fork-0 first (lower ID)");
            System.out.println("  - Philosopher-1: Pick fork-1 first (lower ID)");
            System.out.println("  - Philosopher-2: Pick fork-2 first (lower ID)");
            System.out.println("  - Philosopher-3: Pick fork-3 first (lower ID)");
            System.out.println("  - Philosopher-4: Pick fork-4 first (lower ID)");
            System.out.println("  - All use same locking order → No circular wait → NO DEADLOCK");
        } else {
            System.out.println("\n✗ Philosophers timed out");
        }
    }

    public static void main(String[] args) throws InterruptedException {
        demonstrateNaive();
        Thread.sleep(1000);
        demonstrateSmart();
    }
}

