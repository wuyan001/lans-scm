package com.lans.scm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
@EnableAsync
public class ThreadPoolConfig {

    @Bean("cachedExecutorService")
    public ExecutorService createCachedThreadPool(){
        ExecutorService service = Executors.newCachedThreadPool();
        return service;
    }
}
