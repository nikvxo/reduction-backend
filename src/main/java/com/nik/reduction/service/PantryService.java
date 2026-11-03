package com.nik.reduction.service;

import com.nik.reduction.dto.PantryItemRequest;
import com.nik.reduction.exception.ResourceNotFoundException;
import com.nik.reduction.model.PantryItem;
import com.nik.reduction.repository.PantryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class PantryService {

    private final PantryRepository pantryRepository;

    public PantryService(PantryRepository pantryRepository) {
        this.pantryRepository = pantryRepository;
    }

    public List<PantryItem> getAllItems() {
        return pantryRepository.findAllOrderByExpiration();
    }

    public Optional<PantryItem> getItemById(Long id) {
        return pantryRepository.findById(id);
    }

    @Transactional
    public PantryItem createItem(PantryItemRequest request) {
        validateRequest(request);
        PantryItem item = new PantryItem();
        item.setName(request.getName());
        item.setQuantity(request.getQuantity());
        item.setUnit(request.getUnit());
        item.setExpirationDate(request.getExpirationDate());
        return pantryRepository.save(item);
    }

    @Transactional
    public Optional<PantryItem> updateItem(Long id, PantryItemRequest request) {
        validateRequest(request);
        return pantryRepository.findById(id).map(item -> {
            item.setName(request.getName());
            item.setQuantity(request.getQuantity());
            item.setUnit(request.getUnit());
            item.setExpirationDate(request.getExpirationDate());
            return pantryRepository.save(item);
        });
    }

    @Transactional
    public void deleteItem(Long id) {
        if (!pantryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Pantry item not found: " + id);
        }
        pantryRepository.deleteById(id);
    }

    public List<PantryItem> getExpiringItems(int daysAhead) {
        if (daysAhead < 0) {
            throw new IllegalArgumentException("Days must be zero or greater");
        }
        LocalDate today = LocalDate.now();
        LocalDate futureDate = today.plusDays(daysAhead);
        return pantryRepository.findByExpirationDateBetween(today, futureDate);
    }

    public List<PantryItem> getExpiredItems() {
        return pantryRepository.findByExpirationDateBefore(LocalDate.now());
    }

    public List<String> getIngredientNames() {
        return pantryRepository.findAll().stream()
                .map(PantryItem::getName)
                .distinct()
                .toList();
    }

    private void validateRequest(PantryItemRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("Name is required");
        }
        if (request.getQuantity() == null) {
            throw new IllegalArgumentException("Quantity is required");
        }
        if (request.getQuantity() < 0) {
            throw new IllegalArgumentException("Quantity must be zero or greater");
        }
        if (isBlank(request.getUnit())) {
            throw new IllegalArgumentException("Unit is required");
        }
        if (request.getExpirationDate() == null) {
            throw new IllegalArgumentException("Expiration date is required");
        }
        if (request.getExpirationDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Expiration date must be today or in the future");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
