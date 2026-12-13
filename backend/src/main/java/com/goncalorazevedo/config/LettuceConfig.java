package com.goncalorazevedo.config;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.TimeoutOptions;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.metrics.MicrometerCommandLatencyRecorder;
import io.lettuce.core.metrics.MicrometerOptions;
import io.lettuce.core.resource.ClientResources;
import io.lettuce.core.resource.DefaultClientResources;
import io.lettuce.core.tracing.MicrometerTracing;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;
import java.time.Duration;

@Configuration
public class LettuceConfig {
    private final String redisUri;
    private final Duration commandTimeout;
    private final Duration connectTimeout;

    LettuceConfig(
            @Value("${spring.data.redis.url}") String redisUri,
            @Value("${spring.data.redis.timeout:1s}") Duration commandTimeout,
            @Value("${spring.data.redis.connect-timeout:5s}") Duration connectTimeout
    ) {
        this.redisUri = redisUri;
        this.commandTimeout = commandTimeout;
        this.connectTimeout = connectTimeout;
    }

    @Bean(destroyMethod = "shutdown")
    ClientResources clientResources(ObservationRegistry observationRegistry, MeterRegistry meterRegistry) {
        return DefaultClientResources.builder()
                .tracing(new MicrometerTracing(observationRegistry, "short-redis"))
                .commandLatencyRecorder(new MicrometerCommandLatencyRecorder(meterRegistry, MicrometerOptions.create()))
                .build();
    }

    @Bean(destroyMethod = "shutdown")
    RedisClient redisClient(ClientResources clientResources) {
        RedisURI uri = RedisURI.create(URI.create(redisUri));
        uri.setTimeout(commandTimeout);

        RedisClient client = RedisClient.create(clientResources, uri);
        client.setOptions(ClientOptions.builder()
                .timeoutOptions(TimeoutOptions.enabled(commandTimeout))
                .socketOptions(SocketOptions.builder().connectTimeout(connectTimeout).build())
                .build());
        return client;
    }

    @Bean(destroyMethod = "close")
    StatefulRedisConnection<String, String> connection(RedisClient redisClient) {
        return redisClient.connect();
    }
}
