package com.controller.hotel;

import com.dto.room.RoomRequest;
import com.dto.room.RoomResponse;
import com.security.user.CurrentUser;
import com.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    private final CurrentUser currentUser;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(@PathVariable Long hotelId, @Valid @RequestBody RoomRequest request) {
        return roomService.createRoom(currentUser.id(), hotelId, request);
    }

    @GetMapping
    public List<RoomResponse> getRooms(@PathVariable Long hotelId) {
        return roomService.getRooms(currentUser.id(), hotelId);
    }

    @GetMapping("/{roomId}")
    public RoomResponse getRoom(@PathVariable Long hotelId, @PathVariable Long roomId) {
        return roomService.getRoom(currentUser.id(), hotelId, roomId);
    }

    @PutMapping("/{roomId}")
    public RoomResponse updateRoom(@PathVariable Long hotelId,
                                   @PathVariable Long roomId, @Valid @RequestBody RoomRequest request) {
        return roomService.updateRoom(currentUser.id(), hotelId, roomId, request);
    }

    @DeleteMapping("/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable Long hotelId, @PathVariable Long roomId) {
        roomService.deleteRoom(currentUser.id(), hotelId, roomId);
    }
}
