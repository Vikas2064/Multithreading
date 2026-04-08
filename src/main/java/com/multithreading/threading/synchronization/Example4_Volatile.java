package com.multithreading.threading.synchronization;

/**
 * Example 4: VOLATILE KEYWORD - Visibility without Synchronization
 *
 * volatile = "Tell all threads this value can change, always read from main memory"
 *
 * Use cases:
 * - Simple flag variables (boolean)
 * - Status indicators
 * - ONLY for simple reads/writes (not for complex operations like counter++)
 */
class VolatileExample {

    // Without volatile, thread might cache this value and not see updates
    private volatile boolean running = true;
    private volatile int taskCount = 0;

    public void processData() {
        System.out.println("Processing started");

        while (running) {
            // Each iteration checks the latest value of 'running'
            // Without volatile, might use cached value and never exit!
            performTask();
        }

        System.out.println("Processing stopped. Tasks completed: " + taskCount);
    }

    private void performTask() {
        try {
            Thread.sleep(100);
            taskCount++;  // ⚠️ Note: This is NOT atomic even with volatile!
            System.out.println("Task completed. Total: " + taskCount);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void stopProcessing() {
        running = false;  // Signal to stop
    }

    public int getTaskCount() {
        return taskCount;
    }
}

/**
 * Test Case: VolatileExample
 *
 * Demonstrates:
 * 1. Volatile flag ensures visibility across threads
 * 2. Without volatile, the processor thread might not see the stop signal
 * 3. volatile is NOT for complex operations (only simple reads/writes)
 * 4. ++ operation is still non-atomic (read-modify-write) even with volatile
 */
class TestVolatile {
    public static void main(String[] args) throws InterruptedException {
        VolatileExample processor = new VolatileExample();

        // Start processing thread
        Thread processorThread = new Thread(
            processor::processData,
            "ProcessorThread"
        );

        processorThread.start();

        // Let it run for 2 seconds
        Thread.sleep(2000);

        System.out.println("\n>>> Sending stop signal from main thread <<<\n");

        // Stop from main thread
        processor.stopProcessing();

        // Wait for processor to finish
        processorThread.join();

        System.out.println("\n=== RESULTS ===");
        System.out.println("Tasks completed: " + processor.getTaskCount());
        System.out.println("\nWhy volatile is needed:");
        System.out.println("1. Without volatile: Processor thread might cache 'running' value");
        System.out.println("   and never see the change from main thread");
        System.out.println("2. With volatile: Change is immediately visible to all threads");
        System.out.println("\n⚠️  Important: volatile is ONLY for visibility");
        System.out.println("    Use synchronized or AtomicInteger for counter operations!");
    }
}


