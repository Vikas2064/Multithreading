package com.multithreading.threading;

public class MyThread extends Thread {
    @Override
    public void run() {
        try{
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
    public static void main(String[] args) throws InterruptedException {
        MyThread myThread = new MyThread();
        System.out.println(myThread.getState());
        myThread.start();
        System.out.println(myThread.getState());  // runnable
        Thread.sleep(100);
        System.out.println(myThread.getState());  // TIMED_WAITING
        myThread.join();
        System.out.println(myThread.getState()); //TERMINATED

    }
}
