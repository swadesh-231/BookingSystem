package com.controller;

import com.dto.room.RoomRequest;
import com.dto.room.RoomResponse;
import com.security.user.CurrentUser;
import com.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/hotels/{hotelId}/rooms")
@RequiredArgsConstructor
public class RoomAdminController {

    private final RoomService roomService;
    private final CurrentUser currentUser;

    @PostMapping
    @Operation(summary = "Create a new room in a hotel", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('ROOM_WRITE')")
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
    public ResponseEntity<RoomResponse> createRoom(@PathVariable Long hotelId,
                                                   @Valid @RequestBody RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(currentUser.id(), hotelId, request));
    }

    @GetMapping
    @Operation(summary = "Get all rooms of a hotel", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('ROOM_READ')")
    public ResponseEntity<List<RoomResponse>> getRooms(@PathVariable Long hotelId) {
        return ResponseEntity.ok(roomService.getRooms(currentUser.id(), hotelId));
    }

    @GetMapping("/{roomId}")
    @Operation(summary = "Get a room", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('ROOM_READ')")
    public ResponseEntity<RoomResponse> getRoom(@PathVariable Long hotelId, @PathVariable Long roomId) {
        return ResponseEntity.ok(roomService.getRoom(currentUser.id(), hotelId, roomId));
    }

    @PutMapping("/{roomId}")
    @Operation(summary = "Update a room", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('ROOM_WRITE')")
    public ResponseEntity<RoomResponse> updateRoom(@PathVariable Long hotelId,
                                                   @PathVariable Long roomId, @Valid @RequestBody RoomRequest request) {
        return ResponseEntity.ok(roomService.updateRoom(currentUser.id(), hotelId, roomId, request));
    }

    @DeleteMapping("/{roomId}")
    @Operation(summary = "Delete a room", tags = "Admin Inventory")
    @PreAuthorize("hasAuthority('ROOM_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long hotelId, @PathVariable Long roomId) {
        roomService.deleteRoom(currentUser.id(), hotelId, roomId);
        return ResponseEntity.noContent().build();
    }
}
