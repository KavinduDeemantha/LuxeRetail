package com.example.order_service.client;

import com.example.order_service.dto.ProductResponse;
import com.example.order_service.exception.UpstreamServiceException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(
            @Value("${clients.product-service.base-url}") String baseUrl
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(3));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public ProductResponse getProduct(Long productId) {
        try {
            ProductResponse product = restClient.get()
                    .uri("/api/products/{id}", productId)
                    .header("Cache-Control", "no-cache")
                    .retrieve()
                    .body(ProductResponse.class);

            if (
                    product == null
                            || !productId.equals(product.id())
                            || product.name() == null
                            || product.effectivePrice() == null
                            || product.effectivePrice().signum() < 0
            ) {
                throw new UpstreamServiceException(
                        "Product service returned an invalid product"
                );
            }

            return product;

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product " + productId + " was not found"
                );
            }

            throw new UpstreamServiceException(
                    "Product service is unavailable",
                    ex
            );

        } catch (RestClientException ex) {
            throw new UpstreamServiceException(
                    "Could not connect to product service",
                    ex
            );
        }
    }
}