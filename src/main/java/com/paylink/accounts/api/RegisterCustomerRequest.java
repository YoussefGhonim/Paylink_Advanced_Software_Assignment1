package com.paylink.accounts.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterCustomerRequest(

        @NotBlank
        @Size(max = 150)
        String fullName,

        @NotBlank
        @Pattern(regexp = "[0-9]{11}")
        String phone,

        @NotBlank
        @Pattern(regexp = "[0-9]{14}")
        String nationalId,

        @NotBlank
        @Size(min = 8, max = 72)
        String password

) {
}
