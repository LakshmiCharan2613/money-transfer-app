package com.moneytransfer.transfer.adapter.web;

import com.moneytransfer.shared.web.ApiError;
import com.moneytransfer.transfer.TransferApi;
import com.moneytransfer.transfer.domain.Transfer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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

/** Thin HTTP adapter: request -> command -> TransferApi -> response. */
@RestController
@RequestMapping("/api")
@Tag(name = "Transfers")
class TransferController {

    private final TransferApi transfers;

    TransferController(TransferApi transfers) {
        this.transfers = transfers;
    }

    @PostMapping("/transfers")
    @Operation(summary = "Transfer money between two accounts",
            description = "The amount is in the source account currency. It is converted with the current "
                    + "rate when the target account uses another currency.")
    @ApiResponse(responseCode = "201", description = "Transfer done")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Account not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "Rejected by a transfer rule or insufficient balance",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "503", description = "Exchange rate could not be obtained",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        Transfer transfer = transfers.transfer(request.toCommand());
        return ResponseEntity.created(URI.create("/api/transfers/" + transfer.id()))
                .body(TransferResponse.from(transfer));
    }

    @GetMapping("/transfers/{transferId}")
    @Operation(summary = "Get a single transfer")
    TransferResponse get(@PathVariable long transferId) {
        return TransferResponse.from(transfers.get(transferId));
    }

    @GetMapping("/accounts/{accountId}/transfers")
    @Operation(summary = "Transfer history of an account, newest first, including failed attempts")
    List<TransferHistoryItem> history(@PathVariable long accountId) {
        return transfers.history(accountId).stream()
                .map(t -> TransferHistoryItem.from(t, accountId))
                .toList();
    }
}
