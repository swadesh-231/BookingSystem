package com.controller.hotel;

import com.dto.inventory.InventoryResponse;
import com.dto.inventory.InventoryUpdateRequest;
import com.security.AuthenticatedUser;
import com.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/inventory/rooms/{roomId}")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    public List<InventoryResponse> getInventory(@AuthenticationPrincipal AuthenticatedUser user,
                                                @PathVariable Long roomId) {
        return inventoryService.getInventory(user.id(), roomId);
    }

    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateInventory(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long roomId,
                                @Valid @RequestBody InventoryUpdateRequest request) {
        inventoryService.updateInventory(user.id(), roomId, request);
    }
}
