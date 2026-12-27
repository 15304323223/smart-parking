package com.rhzl.parking;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智慧停车启动类
 * 同时扫描 parking-server 与 parking-device 两个模块的 Bean
 */
@EnableAsync
@EnableScheduling
@SpringBootApplication(scanBasePackages = "com.rhzl.parking")
@MapperScan("com.rhzl.parking.**.mapper")
public class ParkingApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParkingApplication.class, args);
    }
}
