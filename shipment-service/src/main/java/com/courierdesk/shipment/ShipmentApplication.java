package com.courierdesk.shipment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.courierdesk")
@EnableScheduling
public class ShipmentApplication {
    public static void main(String[] args) { SpringApplication.run(ShipmentApplication.class, args); }
}
