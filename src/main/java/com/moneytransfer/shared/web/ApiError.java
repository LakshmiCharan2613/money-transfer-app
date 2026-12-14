package com.moneytransfer.shared.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/** The single error format used by every endpoint, exactly as the assignment specifies. */
@JsonPropertyOrder({"trace-id", "status", "message"})
public record ApiError(
        @JsonProperty("trace-id") String traceId,
        int status,
        String message) {
}
