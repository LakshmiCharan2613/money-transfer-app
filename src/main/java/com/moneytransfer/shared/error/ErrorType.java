package com.moneytransfer.shared.error;

/**
 * What kind of failure happened, in business terms. The web layer decides
 * which HTTP status each one becomes, so the domain never talks HTTP.
 */
public enum ErrorType {
    INVALID_REQUEST,
    NOT_FOUND,
    CONFLICT,
    REJECTED,
    UNAVAILABLE
}
