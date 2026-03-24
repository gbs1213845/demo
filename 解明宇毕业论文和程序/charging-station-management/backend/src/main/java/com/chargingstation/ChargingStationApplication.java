package com.chargingstation;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 充电桩管理系统启动类
 */
@SpringBootApplication
@MapperScan("com.chargingstation.mapper")
public class ChargingStationApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChargingStationApplication.class, args);
        System.out.println("===========================================");
        System.out.println("充电桩管理系统启动成功！");
        System.out.println("后端访问地址: http://localhost:8080");                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          
        System.out.println("前端访问地址: http://localhost:8081");
        System.out.println("API文档地址: http://localhost:8080/doc.html");
        System.out.println("===========================================");
    }
}

