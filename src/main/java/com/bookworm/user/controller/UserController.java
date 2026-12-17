package com.bookworm.user.controller;

import com.bookworm.security.AuthUser;
import com.bookworm.user.dto.AddressDto;
import com.bookworm.user.dto.AddressRequest;
import com.bookworm.user.dto.UpdateUserRequest;
import com.bookworm.user.dto.UserDto;
import com.bookworm.user.service.AddressService;
import com.bookworm.user.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService users;
    private final AddressService addresses;

    @GetMapping
    public UserDto me(@AuthenticationPrincipal AuthUser auth) {
        return users.me(auth.getId());
    }

    @PutMapping
    public UserDto update(@AuthenticationPrincipal AuthUser auth, @Valid @RequestBody UpdateUserRequest req) {
        return users.update(auth.getId(), req);
    }

    @GetMapping("/addresses")
    public List<AddressDto> addresses(@AuthenticationPrincipal AuthUser auth) {
        return addresses.list(auth.getId());
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressDto addAddress(@AuthenticationPrincipal AuthUser auth, @Valid @RequestBody AddressRequest req) {
        return addresses.create(auth.getId(), req);
    }

    @PutMapping("/addresses/{id}")
    public AddressDto updateAddress(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id,
                                    @Valid @RequestBody AddressRequest req) {
        return addresses.update(auth.getId(), id, req);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        addresses.delete(auth.getId(), id);
    }
}
