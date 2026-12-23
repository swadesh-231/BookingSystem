package com.controller;

import com.dto.inventory.InventoryResponse;
import com.dto.inventory.InventoryUpdateRequest;
import com.security.user.CurrentUser;
import com.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/inventory/rooms/{roomId}")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final CurrentUser currentUser;

    @GetMapping
    @Operation(summary = "Get the inventory of a room", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('INVENTORY_READ')")
    public ResponseEntity<List<InventoryResponse>> getInventory(@PathVariable Long roomId) {
        return ResponseEntity.ok(inventoryService.getInventory(currentUser.id(), roomId));
    }

    @PatchMapping
    @Operation(summary = "Update the inventory of a room", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> updateInventory(@PathVariable Long roomId,
                                                @Valid @RequestBody InventoryUpdateRequest request) {
        inventoryService.updateInventory(currentUser.id(), roomId, request);
        return ResponseEntity.noContent().build();
    }
}
