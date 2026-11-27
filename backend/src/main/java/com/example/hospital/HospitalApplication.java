package com.example.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 的启动入口。
 * 从这里运行 main 后，Spring 会创建应用上下文、扫描组件并启动内置 Web 服务器。
 */
@SpringBootApplication
public class HospitalApplication {
  public static void main(String[] args) {
    // args 是启动时传入的命令行参数，例如覆盖配置中的端口。
    SpringApplication.run(HospitalApplication.class, args);
  }
}
