package com.multithreading.threading;

import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ThreadingApplication {

	public static void main(String[] args) {
        World world = new World();   // new state
//		world.start();    // when World extend thread
		Thread thread = new Thread(world); // when world implements Runnable
		thread.start();   // Runnable


	}

}
