package com.affordmed.vehiclescheduler.config;

import com.affordmed.vehiclescheduler.properties.AuthProperties;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Configuration class for WebClient bean.
 * Configures connection pooling, timeouts, and default headers for HTTP calls.
 */
@Slf4j
@Configuration
public class WebClientConfig {

    /**
     * Creates a configured WebClient bean with authentication and timeout settings.
     *
     * @param authProperties authentication configuration
     * @param apiProperties external API configuration
     * @return configured WebClient instance
     */
    @Bean
    public WebClient webClient(AuthProperties authProperties, ExternalApiProperties apiProperties) {
        log.info("Configuring WebClient with timeout: {}s and retry attempts: {}", 
                 apiProperties.getTimeoutSeconds(), apiProperties.getRetryAttempts());

        // Configure connection pooling
        ConnectionProvider connectionProvider = ConnectionProvider.builder("custom-connection-pool")
                .maxConnections(500)
                .pendingAcquireTimeout(Duration.ofSeconds(apiProperties.getTimeoutSeconds()))
                .pendingAcquireMaxCount(1000)
                .build();

        // Configure HTTP client with timeouts
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, apiProperties.getTimeoutSeconds() * 1000)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .responseTimeout(Duration.ofSeconds(apiProperties.getTimeoutSeconds()))
                .doOnConnected(connection -> {
                    connection.addHandlerLast(new ReadTimeoutHandler(apiProperties.getTimeoutSeconds(), TimeUnit.SECONDS));
                    connection.addHandlerLast(new WriteTimeoutHandler(apiProperties.getTimeoutSeconds(), TimeUnit.SECONDS));
                });

        // Configure exchange strategies for larger payloads
        ExchangeStrategies strategies = ExchangeStrategies.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024)) // 1MB
                .build();

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .exchangeStrategies(strategies)
                .defaultHeader("Authorization", authProperties.getToken())
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("Accept", "application/json")
                .build();
    }
}
