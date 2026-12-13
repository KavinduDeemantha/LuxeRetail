package com.luxeretail.payment_service.controller;

import com.luxeretail.payment_service.dto.PaymentRequest;
import com.luxeretail.payment_service.model.Payment;
import com.luxeretail.payment_service.model.PaymentStatus;
import com.luxeretail.payment_service.repository.PaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;

    public PaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @GetMapping("/order/{orderId}")
    public Payment getByOrder(@PathVariable UUID orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No payment for this order"));
    }

    // Demo payment: there is no real gateway, so a valid request is recorded as SUCCESS
    @PostMapping
    public ResponseEntity<Payment> pay(@RequestBody PaymentRequest request) {
        if (request.orderId() == null
                || request.customerId() == null || request.customerId().isBlank()
                || request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0
                || request.currency() == null || request.currency().length() != 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "orderId, customerId, a positive amount and a 3 letter currency are required");
        }

        // Paying the same order twice returns the first payment instead of charging again
        Optional<Payment> existing = paymentRepository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            return ResponseEntity.ok(existing.get());
        }

        Payment payment = new Payment();
        payment.setOrderId(request.orderId());
        payment.setCustomerId(request.customerId());
        payment.setAmount(request.amount());
        payment.setCurrency(request.currency().toUpperCase());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference("TXN-" + UUID.randomUUID());

        return ResponseEntity.status(HttpStatus.CREATED).body(paymentRepository.save(payment));
    }
}