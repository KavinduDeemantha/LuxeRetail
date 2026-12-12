package com.example.order_service.repository;

import com.example.order_service.entity.ProcessedEvent;
import com.example.order_service.entity.ProcessedEventId;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, ProcessedEventId> {
}