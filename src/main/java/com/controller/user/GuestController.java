package com.controller.user;

import com.dto.guest.GuestRequest;
import com.dto.guest.GuestResponse;
import com.security.AuthenticatedUser;
import com.service.GuestService;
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
@RequestMapping("/users/guests")
@RequiredArgsConstructor
public class GuestController {

    private final GuestService guestService;

    @GetMapping
    public List<GuestResponse> getGuests(@AuthenticationPrincipal AuthenticatedUser user) {
        return guestService.getGuests(user.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GuestResponse addGuest(@AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody GuestRequest request) {
        return guestService.addGuest(user.id(), request);
    }

    @PutMapping("/{guestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateGuest(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long guestId,
                            @Valid @RequestBody GuestRequest request) {
        guestService.updateGuest(user.id(), guestId, request);
    }

    @DeleteMapping("/{guestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGuest(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long guestId) {
        guestService.deleteGuest(user.id(), guestId);
    }
}
