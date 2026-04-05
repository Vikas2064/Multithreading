# Java Multithreading: Complete Explanation of Your Implementation

## Overview
When a Java program starts, one thread is automatically created called the **main thread**. This thread executes your `main()` method. In your project, you've explored two fundamental approaches to create and manage additional threads.

---

## Part 1: Creating Threads - Two Approaches

### Approach 1: Extending the Thread Class
You can create a thread by extending the `Thread` class and overriding its `run()` method. This is shown in your `World` class (commented out):

```java
public class World extends Thread {
    @Override
    public void run() {
        for(int i=0; i<100; i++) {
            System.out.println("world");
        }
    }
}
```

**Usage:** `new World().start();`

### Approach 2: Implementing the Runnable Interface (Your Current Implementation)
This is the **preferred approach**. You implement `Runnable` and pass an instance to a `Thread` object:

```java
public class World implements Runnable {
    @Override
    public void run() {
        for(int i=0; i<100; i++) {
            System.out.println(Thread.currentThread().getName());
        }
    }
}
```

**Why Runnable is better:** Java supports only single inheritance. By implementing `Runnable`, your class can still extend another class if needed.

**Usage in ThreadingApplication.java:**
```java
World world = new World();           // NEW state
Thread thread = new Thread(world);   // Thread created, still NEW
thread.start();                       // RUNNABLE state (execution begins)
```

**Key Point:** Always call `start()`, never `run()` directly. Calling `run()` executes it in the current thread, not a new thread.

---

## Part 2: Understanding Thread Lifecycle (MyThread.java)

Your `MyThread` class demonstrates the **thread state transitions**:

```java
public class MyThread extends Thread {
    @Override
    public void run() {
        try {
            Thread.sleep(1000);  // Sleep for 1 second
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
    
    public static void main(String[] args) throws InterruptedException {
        MyThread myThread = new MyThread();
        System.out.println(myThread.getState());      // ① NEW
        
        myThread.start();
        System.out.println(myThread.getState());      // ② RUNNABLE
        
        Thread.sleep(100);
        System.out.println(myThread.getState());      // ③ TIMED_WAITING
        
        myThread.join();                              // Waits for myThread to finish (main thread is WAITING)
        System.out.println(myThread.getState());      // ④ TERMINATED
    }
}
```

### Thread States Explained:

| State | Description | In Your Code |
|-------|-------------|--------------|
| **NEW** | Thread object created but not started | Before `start()` is called |
| **RUNNABLE** | Thread is ready and waiting for CPU time | After `start()` is called |
| **TIMED_WAITING** | Thread is sleeping or waiting with a timeout | Inside `Thread.sleep(1000)` |
| **WAITING** | Thread waiting indefinitely for another thread | At `join()` (in main thread) |
| **BLOCKED** | Thread waiting for a monitor lock (synchronized block) | Not shown in your code |
| **TERMINATED** | Thread has finished execution | After `run()` completes |

**Important Methods:**
- `start()`: Starts the thread (transitions to RUNNABLE)
- `sleep()`: Pauses execution (TIMED_WAITING state)
- `join()`: Makes one thread wait for another to complete
- `getState()`: Returns the current state of the thread

---

## Part 3: Getting Thread Information

In your `World` class, you use `Thread.currentThread().getName()` to identify which thread is executing:

```java
System.out.println(Thread.currentThread().getName());
```

By default, threads are named like `Thread-0`, `Thread-1`, etc. You can also set custom names:

```java
Thread thread = new Thread(world);
thread.setName("MyCustomThread");
```

---

## Summary: What You've Learned

✅ **Main Thread:** Automatically created and runs your `main()` method

✅ **Two Ways to Create Threads:**
   - Extend `Thread` class (less flexible)
   - Implement `Runnable` interface (recommended, more flexible)

✅ **Thread Lifecycle:** NEW → RUNNABLE → (TIMED_WAITING/WAITING/BLOCKED) → TERMINATED

✅ **Important Methods:** `start()`, `run()`, `sleep()`, `join()`, `getState()`, `currentThread()`

✅ **Key Rule:** Always call `start()`, not `run()` directly

