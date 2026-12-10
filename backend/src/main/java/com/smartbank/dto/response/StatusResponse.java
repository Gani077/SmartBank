package com.smartbank.dto.response;

/** Liveness response; does not claim database or banking readiness. */
public record StatusResponse(String application, String status, String mode) {
}
