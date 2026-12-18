package com.lans.scm.hycsync.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableScheduling
@MapperScan("com.lans.scm.hycsync.mapper")
public class HycSyncAutoConfig {
    public static final int DEFAULT_HTTP_TIMEOUT_MS = 10_000;

    @Bean("hycRestClient")
    public RestClient hycRestClient(
            @Value("${hyc.sync.http.connect-timeout-ms:10000}") int connectTimeoutMs,
            @Value("${hyc.sync.http.read-timeout-ms:10000}") int readTimeoutMs
    ) {
        return createRestClient(connectTimeoutMs, readTimeoutMs);
    }

    public static RestClient createRestClient(int connectTimeoutMs, int readTimeoutMs) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }
}
