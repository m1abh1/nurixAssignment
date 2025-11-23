package com.example.demo.config;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "job")
public class JobConfig {

    private Integer batchSize;
    private Integer leaseSeconds;
    private Integer threadPoolSize;
    private String ownerId;
}
