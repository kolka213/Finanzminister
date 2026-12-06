package de.schwabe.finanzminister.contract;

import de.schwabe.finanzminister.category.Category;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public record ContractDto(Long id, String name, @Nullable Long categoryId, @Nullable String categoryName,
        @Nullable String categoryCode, @Nullable String categoryColor, BillingInterval interval,
        BigDecimal expectedAmount, BigDecimal monthlyCost, @Nullable LocalDate firstSeen, @Nullable LocalDate lastSeen,
        @Nullable LocalDate nextDue, boolean active, boolean ignored, long bookingCount) {

    public static ContractDto from(final Contract contract, final long bookingCount) {
        final Optional<Category> category = contract.getCategory();
        return new ContractDto(contract.getId(), contract.getName(), category.map(Category::getId).orElse(null),
                category.map(Category::getName).orElse(null), category.flatMap(Category::getCode).orElse(null),
                category.map(Category::getColor).orElse(null),
                contract.getBillingInterval(), contract.getExpectedAmount(), contract.getMonthlyCost(),
                contract.getFirstSeen().orElse(null), contract.getLastSeen().orElse(null),
                contract.getNextDue().orElse(null), contract.isActive(), contract.isIgnored(), bookingCount);
    }
}
