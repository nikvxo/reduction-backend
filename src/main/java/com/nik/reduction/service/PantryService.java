package com.nik.reduction.service;

import com.nik.reduction.dto.PantryItemRequest;
import com.nik.reduction.exception.ResourceNotFoundException;
import com.nik.reduction.model.PantryItem;
import com.nik.reduction.model.UserAccount;
import com.nik.reduction.repository.PantryRepository;
import com.nik.reduction.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class PantryService {

    private final PantryRepository pantryRepository;
    private final UserAccountRepository userRepository;

    public PantryService(PantryRepository pantryRepository, UserAccountRepository userRepository) {
        this.pantryRepository = pantryRepository;
        this.userRepository = userRepository;
    }

    public List<PantryItem> getAllItems(Long ownerId) {
        return pantryRepository.findAllOrderByExpiration(ownerId);
    }

    public Page<PantryItem> getItems(Long ownerId, Pageable pageable) {
        return pantryRepository.findAllByOwnerId(ownerId, pageable);
    }

    public Optional<PantryItem> getItemById(Long id, Long ownerId) {
        return pantryRepository.findByIdAndOwnerId(id, ownerId);
    }

    @Transactional
    public PantryItem createItem(PantryItemRequest request, Long ownerId) {
        PantryItem item = new PantryItem();
        item.setOwner(getOwner(ownerId));
        item.setName(request.getName());
        item.setQuantity(request.getQuantity());
        item.setUnit(request.getUnit());
        item.setExpirationDate(request.getExpirationDate());
        return pantryRepository.save(item);
    }

    @Transactional
    public Optional<PantryItem> updateItem(Long id, PantryItemRequest request, Long ownerId) {
        return pantryRepository.findByIdAndOwnerId(id, ownerId).map(item -> {
            item.setName(request.getName());
            item.setQuantity(request.getQuantity());
            item.setUnit(request.getUnit());
            item.setExpirationDate(request.getExpirationDate());
            return pantryRepository.save(item);
        });
    }

    @Transactional
    public void deleteItem(Long id, Long ownerId) {
        if (!pantryRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResourceNotFoundException("Pantry item not found: " + id);
        }
        pantryRepository.deleteById(id);
    }

    public List<PantryItem> getExpiringItems(int daysAhead, Long ownerId) {
        if (daysAhead < 0) {
            throw new IllegalArgumentException("Days must be zero or greater");
        }
        LocalDate today = LocalDate.now();
        LocalDate futureDate = today.plusDays(daysAhead);
        return pantryRepository.findByOwnerIdAndExpirationDateBetween(ownerId, today, futureDate);
    }

    public List<PantryItem> getExpiredItems(Long ownerId) {
        return pantryRepository.findByOwnerIdAndExpirationDateBefore(ownerId, LocalDate.now());
    }

    public List<String> getIngredientNames(Long ownerId) {
        return pantryRepository.findAllOrderByExpiration(ownerId).stream()
                .map(PantryItem::getName)
                .distinct()
                .toList();
    }

    private UserAccount getOwner(Long ownerId) {
        return userRepository.getReferenceById(ownerId);
    }
}
