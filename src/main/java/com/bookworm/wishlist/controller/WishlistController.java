package com.bookworm.wishlist.controller;

import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.security.AuthUser;
import com.bookworm.wishlist.service.WishlistService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlist;

    @GetMapping
    public List<BookSummaryDto> list(@AuthenticationPrincipal AuthUser auth) {
        return wishlist.list(auth.getId());
    }

    @PostMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@AuthenticationPrincipal AuthUser auth, @PathVariable Long bookId) {
        wishlist.add(auth.getId(), bookId);
    }

    @DeleteMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal AuthUser auth, @PathVariable Long bookId) {
        wishlist.remove(auth.getId(), bookId);
    }
}
