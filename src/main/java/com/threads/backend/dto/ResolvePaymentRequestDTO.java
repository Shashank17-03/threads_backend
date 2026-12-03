package com.threads.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// An admin's decision on a payment that needed review.
public record ResolvePaymentRequestDTO(
        @NotBlank(message = "A resolution note is required")
        @Size(max = 200, message = "Resolution note must be at most 200 characters")
        String note) {
}
