package com.mnetplus.livetally;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class LiveTallyApplication {

    public static void main(String[] args) {
        SpringApplication.run(LiveTallyApplication.class, args);
    }
}
