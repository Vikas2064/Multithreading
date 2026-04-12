package com.multithreading.threading.threadVsRunnable;

public class MyThread extends Thread {
    public MyThread(String name) {
        super(name);   // for renaming the thread
    }
    @Override
    public void run() {
        try{
            for(int i=0;i<10;i++){
                Thread.sleep(1000);
                System.out.println(Thread.currentThread().getName()+" - priority: "+ Thread.currentThread().getPriority()+" count: "+i);
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
    public static void main(String[] args) throws InterruptedException {
        MyThread myThread = new MyThread("MyThread");
        System.out.println(myThread.getState());
        myThread.setPriority(Thread.MIN_PRIORITY);
        myThread.start();

    }
}
