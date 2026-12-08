package com.paylink.accounts.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountStatusRequest(

        @NotBlank
        @Size(max = 500)
        String reason

) {
}
