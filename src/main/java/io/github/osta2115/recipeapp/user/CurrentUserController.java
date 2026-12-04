package io.github.osta2115.recipeapp.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
class CurrentUserController {

    @GetMapping("/me")
    CurrentUserResponse currentUser(@AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser authenticatedUser) {
        return CurrentUserResponse.from(authenticatedUser);
    }
}
