package de.schwabe.finanzminister.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

public record CreateAccountRequest(
        @NotBlank @Size(max = 120) String name,
        @Nullable @Pattern(regexp = "^[A-Za-z]{2}[0-9]{2}[A-Za-z0-9 ]{11,40}$", message = "is not a valid IBAN")
        String iban,
        @NotNull BankFormat bankFormat) {

    /**
     * Removes spaces and normalizes the spelling of the IBAN.
     */
    public CreateAccountRequest normalized() {
        return new CreateAccountRequest(this.name.strip(), Iban.normalize(this.iban).orElse(null), this.bankFormat);
    }
}
