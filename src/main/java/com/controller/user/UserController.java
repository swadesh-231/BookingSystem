package com.controller.user;

import com.dto.booking.BookingResponse;
import com.dto.user.ProfileUpdateRequest;
import com.dto.user.UserResponse;
import com.security.AuthenticatedUser;
import com.service.BookingService;
import com.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final BookingService bookingService;

    @GetMapping("/profile")
    public UserResponse getProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return userService.getProfile(user.id());
    }

    @PatchMapping("/profile")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateProfile(@AuthenticationPrincipal AuthenticatedUser user,
                              @Valid @RequestBody ProfileUpdateRequest request) {
        userService.updateProfile(user.id(), request);
    }

    @GetMapping("/myBookings")
    public List<BookingResponse> getBookings(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.getBookings(user.id());
    }

    @PostMapping("/hotel-manager")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void becomeHotelManager(@AuthenticationPrincipal AuthenticatedUser user) {
        userService.becomeHotelManager(user.id());
    }
}
