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
 * Produces the application-wide {@link WebClient} bean.
 *
 * Configuration applied:
 *   - Connection pool with 500 max connections
 *   - Connect / read / write timeouts driven by {@link ExternalApiProperties}
 *   - Default Authorization and content-type headers for every outbound request
 *   - 1 MB in-memory buffer for response bodies
 */
@Slf4j
@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient(AuthProperties authProps, ExternalApiProperties apiProps) {
        log.info("Building WebClient — timeout: {}s, retries: {}",
                apiProps.getTimeoutSeconds(), apiProps.getRetryAttempts());

        ConnectionProvider pool = ConnectionProvider.builder("scheduler-pool")
                .maxConnections(500)
                .pendingAcquireTimeout(Duration.ofSeconds(apiProps.getTimeoutSeconds()))
                .pendingAcquireMaxCount(1000)
                .build();

        HttpClient httpClient = HttpClient.create(pool)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, apiProps.getTimeoutSeconds() * 1000)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .responseTimeout(Duration.ofSeconds(apiProps.getTimeoutSeconds()))
                .doOnConnected(conn -> {
                    conn.addHandlerLast(new ReadTimeoutHandler(
                            apiProps.getTimeoutSeconds(), TimeUnit.SECONDS));
                    conn.addHandlerLast(new WriteTimeoutHandler(
                            apiProps.getTimeoutSeconds(), TimeUnit.SECONDS));
                });

        ExchangeStrategies strategies = ExchangeStrategies.builder()
                .codecs(cfg -> cfg.defaultCodecs().maxInMemorySize(1024 * 1024))
                .build();

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .exchangeStrategies(strategies)
                .defaultHeader("Authorization", authProps.getToken())
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("Accept", "application/json")
                .build();
    }
}
