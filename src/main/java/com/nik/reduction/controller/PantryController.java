package com.nik.reduction.controller;

import com.nik.reduction.dto.PageResponse;
import com.nik.reduction.dto.PantryItemRequest;
import com.nik.reduction.model.PantryItem;
import com.nik.reduction.service.PantryService;
import com.nik.reduction.util.PaginationSupport;
import com.nik.reduction.util.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/pantry")
@Tag(name = "Pantry", description = "Manage pantry items and expiration dates")
@Validated
public class PantryController {

    private final PantryService pantryService;

    public PantryController(PantryService pantryService) {
        this.pantryService = pantryService;
    }

    @GetMapping
    @Operation(summary = "List pantry items", description = "Returns pantry items ordered by expiration date.")
    public List<PantryItem> getAllItems(@AuthenticationPrincipal Jwt jwt) {
        return pantryService.getAllItems(AuthenticatedUser.id(jwt));
    }

    @GetMapping("/page")
    @Operation(summary = "List a page of pantry items")
    public PageResponse<PantryItem> getItemsPage(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must be at most 100") int size,
            @RequestParam(defaultValue = "expirationDate") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            @AuthenticationPrincipal Jwt jwt) {
        Pageable pageable = PaginationSupport.create(
                page, size, sort, direction, Set.of("name", "expirationDate", "createdAt"));
        return PageResponse.from(pantryService.getItems(AuthenticatedUser.id(jwt), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PantryItem> getItemById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return pantryService.getItemById(id, AuthenticatedUser.id(jwt))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Create a pantry item")
    public ResponseEntity<PantryItem> createItem(
            @Valid @RequestBody PantryItemRequest request, @AuthenticationPrincipal Jwt jwt) {
        PantryItem created = pantryService.createItem(request, AuthenticatedUser.id(jwt));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PantryItem> updateItem(
            @PathVariable Long id,
            @Valid @RequestBody PantryItemRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return pantryService.updateItem(id, request, AuthenticatedUser.id(jwt))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        pantryService.deleteItem(id, AuthenticatedUser.id(jwt));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/expiring")
    public List<PantryItem> getExpiringItems(
            @RequestParam(defaultValue = "7") int days, @AuthenticationPrincipal Jwt jwt) {
        return pantryService.getExpiringItems(days, AuthenticatedUser.id(jwt));
    }

    @GetMapping("/expired")
    public List<PantryItem> getExpiredItems(@AuthenticationPrincipal Jwt jwt) {
        return pantryService.getExpiredItems(AuthenticatedUser.id(jwt));
    }
}
