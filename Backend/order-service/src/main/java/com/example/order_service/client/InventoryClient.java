package com.example.order_service.client;

import com.example.order_service.dto.InventoryReservationRequest;
import com.example.order_service.dto.InventoryReservationResponse;
import com.example.order_service.dto.OrderItemRequest;

import com.example.order_service.exception.OutOfStockException;
import com.example.order_service.exception.UpstreamServiceException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(
            @Value("${clients.inventory-service.base-url}") String baseUrl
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

    public UUID reserveStock(
            UUID orderId,
            List<OrderItemRequest> items
    ) {
        InventoryReservationRequest request =
                new InventoryReservationRequest(orderId, items);

        try {
            InventoryReservationResponse response =
                    restClient.post()
                            .uri("/api/inventory/reservations")
                            .body(request)
                            .retrieve()
                            .body(InventoryReservationResponse.class);

            if (
                    response == null
                            || response.reservationId() == null
                            || !orderId.equals(response.orderId())
                            || !"RESERVED".equals(response.status())
            ) {
                throw new UpstreamServiceException(
                        "Inventory reservation outcome is unknown"
                );
            }

            return response.reservationId();

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 409) {
                throw new OutOfStockException();
            }

            throw new UpstreamServiceException(
                    "Inventory reservation outcome is unknown",
                    ex
            );

        } catch (RestClientException ex) {
            throw new UpstreamServiceException(
                    "Could not confirm inventory reservation",
                    ex
            );
        }
    }
}