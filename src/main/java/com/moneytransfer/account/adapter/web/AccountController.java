package com.moneytransfer.account.adapter.web;

import com.moneytransfer.account.AccountApi;
import com.moneytransfer.account.AccountView;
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
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Accounts")
class AccountController {

    private final AccountApi accounts;

    AccountController(AccountApi accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/users/{userId}/accounts")
    @Operation(summary = "Open an account for a user, with an optional opening balance")
    ResponseEntity<AccountView> open(@PathVariable long userId, @Valid @RequestBody OpenAccountRequest request) {
        AccountView account = accounts.open(userId, request.currency(), request.openingBalance());
        return ResponseEntity.created(URI.create("/api/accounts/" + account.id())).body(account);
    }

    @GetMapping("/users/{userId}/accounts")
    @Operation(summary = "List the accounts of a user")
    List<AccountView> listForUser(@PathVariable long userId) {
        return accounts.listForUser(userId);
    }

    @GetMapping("/accounts/{accountId}")
    @Operation(summary = "Get an account with its current balance")
    AccountView get(@PathVariable long accountId) {
        return accounts.get(accountId);
    }
}
