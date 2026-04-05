package com.multithreading.threading;

//public class World extends Thread {
//
//    @Override
//    public void run() {
//        for(int i=0;i<100;i++) {
//            System.out.println("world");
//            System.out.println(Thread.currentThread().getName());
//        }
//
//    }
//}

public class World implements Runnable {
    @Override
    public void run() {
        for(int i=0;i<100;i++) {
            System.out.println(Thread.currentThread().getName());
        }
    }
}
