package com.college.chat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Java Real-Time Chat Application with Conflict Detection
 * B.Tech Information Technology Mini Project
 * 
 * Main Entry Point
 */
@SpringBootApplication
public class ChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChatApplication.class, args);
        System.out.println("====================================================================");
        System.out.println(" SyncWave Chat Application with Conflict Detection Engine Started! ");
        System.out.println(" URL: http://localhost:8080                                         ");
        System.out.println(" H2 Console: http://localhost:8080/h2-console                       ");
        System.out.println(" Demo Users: alice / bob / charlie (password: password123)          ");
        System.out.println("====================================================================");
    }
}
