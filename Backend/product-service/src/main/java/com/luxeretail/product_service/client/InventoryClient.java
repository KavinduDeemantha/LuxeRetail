package com.luxeretail.product_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(@Value("${clients.inventory-service.base-url}") String baseUrl) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    // Returns null when inventory is down or has no record, so product pages still load
    public Integer availableStock(Long productId) {
        try {
            Map<?, ?> body = restClient.get()
                    .uri("/api/inventory/{id}", productId)
                    .retrieve()
                    .body(Map.class);
            return body == null ? null : ((Number) body.get("availableStock")).intValue();
        } catch (Exception ex) {
            return null;
        }
    }
}