package com.courierdesk.shipment;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record Receiver(@NotBlank @Size(max = 100) String name,
                       @NotBlank @Pattern(regexp = "[0-9]{10}", message = "must be 10 digits") String phone,
                       @NotBlank @Email @Size(max = 200) String email,
                       @NotBlank @Size(max = 500) String address) {}
