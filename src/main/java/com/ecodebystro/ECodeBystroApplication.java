package com.ecodebystro;

import com.ecodebystro.infrastructure.security.JwtConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtConfig.class)
public class ECodeBystroApplication {

    public static void main(String[] args) {
        SpringApplication.run(ECodeBystroApplication.class, args);
    }
}
