package com.controller.hotel;

import com.dto.room.RoomRequest;
import com.dto.room.RoomResponse;
import com.security.AuthenticatedUser;
import com.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/hotels/{hotelId}/rooms")
@RequiredArgsConstructor
public class RoomAdminController {

    private final RoomService roomService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId,
                                   @Valid @RequestBody RoomRequest request) {
        return roomService.createRoom(user.id(), hotelId, request);
    }

    @GetMapping
    public List<RoomResponse> getRooms(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId) {
        return roomService.getRooms(user.id(), hotelId);
    }

    @GetMapping("/{roomId}")
    public RoomResponse getRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId,
                                @PathVariable Long roomId) {
        return roomService.getRoom(user.id(), hotelId, roomId);
    }

    @PutMapping("/{roomId}")
    public RoomResponse updateRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId,
                                   @PathVariable Long roomId, @Valid @RequestBody RoomRequest request) {
        return roomService.updateRoom(user.id(), hotelId, roomId, request);
    }

    @DeleteMapping("/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId,
                           @PathVariable Long roomId) {
        roomService.deleteRoom(user.id(), hotelId, roomId);
    }
}
