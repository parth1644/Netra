package com.visionaid;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Netra Backend — Spring Boot 3.x entry point.
 *
 * <p>This application serves as the Command Center for the Netra assistive
 * technology platform. It provides:
 * <ul>
 *   <li>Device-ID based invisible authentication (JWT)</li>
 *   <li>A gateway proxy to the Python YOLO26-Nano AI engine</li>
 *   <li>MySQL-backed safety history logging</li>
 *   <li>Daily SafetyAnalytics scheduler for caregiver alerts</li>
 * </ul>
 */
@SpringBootApplication
@EnableScheduling
public class NetraApplication {

    public static void main(String[] args) {
        SpringApplication.run(NetraApplication.class, args);
        System.out.println("Netra Backend started successfully!");
    }
}
