package com.multithreading.threading.synchronization;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Collections;

/**
 * Example 7: THREAD-SAFE COLLECTIONS
 *
 * Collections for concurrent access:
 * - CopyOnWriteArrayList: Good for read-heavy workloads
 * - ConcurrentHashMap: Efficient concurrent map
 * - BlockingQueue: Producer-consumer patterns
 * - Collections.synchronizedList(): Simple synchronized list
 */

/**
 * 1. CopyOnWriteArrayList - Thread-safe list for read-heavy scenarios
 * Every write creates a copy of the array (expensive writes, fast reads)
 */
class CopyOnWriteArrayListExample {
    private CopyOnWriteArrayList<String> list = new CopyOnWriteArrayList<>();

    public void add(String item) {
        list.add(item);
        System.out.println(Thread.currentThread().getName() + " added: " + item);
    }

    public void printAll() {
        System.out.println(Thread.currentThread().getName() + " reading: " + list);
    }

    public int size() {
        return list.size();
    }
}

/**
 * 2. ConcurrentHashMap - Thread-safe map with segment-based locking
 * Multiple threads can read/write to different segments simultaneously
 */
class ConcurrentHashMapExample {
    private ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();

    public void put(String key, int value) {
        map.put(key, value);
        System.out.println(Thread.currentThread().getName() + " put: " + key + " = " + value);
    }

    public int get(String key) {
        return map.getOrDefault(key, 0);
    }

    public void printAll() {
        System.out.println(Thread.currentThread().getName() + " map: " + map);
    }
}

/**
 * 3. BlockingQueue - Thread-safe queue for producer-consumer pattern
 */
class BlockingQueueExample {
    private BlockingQueue<String> queue = new LinkedBlockingQueue<>(10);

    public void produce(String item) throws InterruptedException {
        queue.put(item);  // Blocks if queue is full
        System.out.println(Thread.currentThread().getName() + " produced: " + item);
    }

    public String consume() throws InterruptedException {
        String item = queue.take();  // Blocks if queue is empty
        System.out.println(Thread.currentThread().getName() + " consumed: " + item);
        return item;
    }

    public int size() {
        return queue.size();
    }
}

/**
 * Test Cases
 */
class TestConcurrentCollections {

    public static void testCopyOnWriteArrayList() throws InterruptedException {
        System.out.println("=== Test 1: CopyOnWriteArrayList ===\n");

        CopyOnWriteArrayListExample example = new CopyOnWriteArrayListExample();

        // Writer threads
        Thread[] writers = new Thread[3];
        for (int i = 0; i < 3; i++) {
            final int id = i;
            writers[i] = new Thread(() -> {
                for (int j = 0; j < 3; j++) {
                    example.add("Item-" + id + "-" + j);
                    try { Thread.sleep(100); } catch (InterruptedException e) {}
                }
            }, "Writer-" + i);
        }

        // Reader threads
        Thread[] readers = new Thread[2];
        for (int i = 0; i < 2; i++) {
            final int id = i;
            readers[i] = new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    example.printAll();
                    try { Thread.sleep(150); } catch (InterruptedException e) {}
                }
            }, "Reader-" + i);
        }

        // Start all threads
        for (Thread t : writers) t.start();
        for (Thread t : readers) t.start();

        // Wait for completion
        for (Thread t : writers) t.join();
        for (Thread t : readers) t.join();

        System.out.println("\nFinal size: " + example.size());
        System.out.println("Readers could read while writers were writing!");
    }

    public static void testConcurrentHashMap() throws InterruptedException {
        System.out.println("\n=== Test 2: ConcurrentHashMap ===\n");

        ConcurrentHashMapExample example = new ConcurrentHashMapExample();

        // Writer threads
        Thread[] writers = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int id = i;
            writers[i] = new Thread(() -> {
                for (int j = 0; j < 5; j++) {
                    example.put("Key-" + id + "-" + j, id * 10 + j);
                    try { Thread.sleep(50); } catch (InterruptedException e) {}
                }
            }, "Writer-" + i);
        }

        // Reader threads
        Thread[] readers = new Thread[2];
        for (int i = 0; i < 2; i++) {
            final int id = i;
            readers[i] = new Thread(() -> {
                for (int j = 0; j < 8; j++) {
                    example.printAll();
                    try { Thread.sleep(100); } catch (InterruptedException e) {}
                }
            }, "Reader-" + id);
        }

        // Start all threads
        for (Thread t : writers) t.start();
        for (Thread t : readers) t.start();

        // Wait for completion
        for (Thread t : writers) t.join();
        for (Thread t : readers) t.join();

        System.out.println("\nConcurrentHashMap allows multiple threads to read/write simultaneously!");
    }

    public static void testBlockingQueue() throws InterruptedException {
        System.out.println("\n=== Test 3: BlockingQueue (Producer-Consumer) ===\n");

        BlockingQueueExample example = new BlockingQueueExample();

        // Producer threads
        Thread[] producers = new Thread[2];
        for (int i = 0; i < 2; i++) {
            final int id = i;
            producers[i] = new Thread(() -> {
                try {
                    for (int j = 0; j < 5; j++) {
                        example.produce("Data-" + id + "-" + j);
                        Thread.sleep(100);
                    }
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }, "Producer-" + i);
        }

        // Consumer threads
        Thread[] consumers = new Thread[2];
        for (int i = 0; i < 2; i++) {
            final int id = i;
            consumers[i] = new Thread(() -> {
                try {
                    for (int j = 0; j < 5; j++) {
                        example.consume();
                        Thread.sleep(150);
                    }
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }, "Consumer-" + id);
        }

        // Start all threads
        for (Thread t : producers) t.start();
        for (Thread t : consumers) t.start();

        // Wait for completion
        for (Thread t : producers) t.join();
        for (Thread t : consumers) t.join();

        System.out.println("\nQueue is empty after all operations: " + (example.size() == 0));
    }

    public static void compareCollections() throws InterruptedException {
        System.out.println("\n=== Comparison: Regular List vs Thread-Safe Collections ===\n");

        // Test 1: Regular ArrayList (NOT thread-safe)
        System.out.println("Test 1: ArrayList (NOT thread-safe)");
        List<String> unsafeList = new ArrayList<>();

        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 100; i++) {
                unsafeList.add("Item-" + i);
            }
        });

        Thread t2 = new Thread(() -> {
            try {
                for (String item : unsafeList) {
                    System.out.print("");  // Just iterate
                }
            } catch (Exception e) {
                System.out.println("❌ Exception: " + e.getClass().getSimpleName());
            }
        });

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("Size: " + unsafeList.size());

        // Test 2: Collections.synchronizedList (Thread-safe, but slower)
        System.out.println("\nTest 2: Collections.synchronizedList (Thread-safe)");
        List<String> syncList = Collections.synchronizedList(new ArrayList<>());

        Thread t3 = new Thread(() -> {
            for (int i = 0; i < 100; i++) {
                syncList.add("Item-" + i);
            }
        });

        Thread t4 = new Thread(() -> {
            try {
                for (int i = 0; i < 100; i++) {
                    if (!syncList.isEmpty()) {
                        String item = syncList.get(0);
                    }
                }
            } catch (Exception e) {
                System.out.println("❌ Exception: " + e.getClass().getSimpleName());
            }
        });

        t3.start();
        t4.start();
        t3.join();
        t4.join();

        System.out.println("✓ No exception occurred");
        System.out.println("Size: " + syncList.size());

        // Test 3: CopyOnWriteArrayList (Thread-safe, best for read-heavy)
        System.out.println("\nTest 3: CopyOnWriteArrayList (Thread-safe, optimized for reads)");
        List<String> cowList = new CopyOnWriteArrayList<>();

        Thread t5 = new Thread(() -> {
            for (int i = 0; i < 100; i++) {
                cowList.add("Item-" + i);
            }
        });

        Thread t6 = new Thread(() -> {
            try {
                for (int i = 0; i < 100; i++) {
                    if (!cowList.isEmpty()) {
                        String item = cowList.get(0);
                    }
                }
            } catch (Exception e) {
                System.out.println("❌ Exception: " + e.getClass().getSimpleName());
            }
        });

        t5.start();
        t6.start();
        t5.join();
        t6.join();

        System.out.println("✓ No exception occurred");
        System.out.println("Size: " + cowList.size());
    }

    public static void main(String[] args) throws InterruptedException {
        testCopyOnWriteArrayList();
        testConcurrentHashMap();
        testBlockingQueue();
        compareCollections();

        System.out.println("\n=== Summary of Thread-Safe Collections ===");
        System.out.println("1. CopyOnWriteArrayList: Best for READ-HEAVY workloads");
        System.out.println("2. ConcurrentHashMap: Efficient concurrent map (segment-based)");
        System.out.println("3. BlockingQueue: Producer-consumer pattern");
        System.out.println("4. Collections.synchronized*: Simple but less efficient");
        System.out.println("\n✓ Always use appropriate thread-safe collection for concurrent access!");
    }
}

