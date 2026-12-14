package com.moneytransfer.user.adapter.web;

import com.moneytransfer.user.UserApi;
import com.moneytransfer.user.UserView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Thin HTTP adapter: validate input, call the port, return the result. No business logic here. */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
class UserController {

    private final UserApi users;

    UserController(UserApi users) {
        this.users = users;
    }

    @PostMapping
    @Operation(summary = "Create a user")
    ResponseEntity<UserView> create(@Valid @RequestBody CreateUserRequest request) {
        UserView user = users.register(request.name(), request.email());
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Get a user")
    UserView get(@PathVariable long userId) {
        return users.get(userId);
    }
}
