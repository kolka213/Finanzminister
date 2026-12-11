package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.booking.AssignCategoriesResult;
import de.schwabe.finanzminister.booking.BookingFilter;
import de.schwabe.finanzminister.booking.BookingPage;
import de.schwabe.finanzminister.booking.BookingService;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import java.util.List;
import java.util.Optional;

/**
 * MCP tools to search transactions and to categorize them by hand.
 */
@McpToolErrors
public class TransactionTools {

    private final BookingService bookingService;

    public TransactionTools(final BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Tool(description = "Searches the user's transactions, newest first, with income and expense totals of all "
            + "matches. Amounts are negative for expenses. countedAmount is what counts in the totals: transfers "
            + "between own accounts (category kind TRANSFER) never count, and expenses linked to refunds only count "
            + "with their remainder (refundLinkId, nettedAmount). Use page/size to page through results.",
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = true))
    public BookingPage searchTransactions(
            @ToolArg(description = "First booking date, YYYY-MM-DD") final Optional<String> from,
            @ToolArg(description = "Last booking date, YYYY-MM-DD") final Optional<String> to,
            @ToolArg(description = "Only this account (id from listAccounts)") final Optional<Long> accountId,
            @ToolArg(description = "Only this category (id from listCategories)") final Optional<Long> categoryId,
            @ToolArg(description = "Only transactions without category", defaultValue = "false")
            final boolean uncategorizedOnly,
            @ToolArg(description = "Text in payee or reference, case-insensitive") final Optional<String> search,
            @ToolArg(description = "Page number starting at 0", defaultValue = "0") final int page,
            @ToolArg(description = "Page size, at most 200", defaultValue = "50") final int size) {
        final BookingFilter filter = new BookingFilter(accountId, categoryId, Optional.empty(), uncategorizedOnly,
                McpArguments.optionalDate(from), McpArguments.optionalDate(to), search);
        return this.bookingService.search(filter, page, Math.clamp(size, 1, McpArguments.MAX_ITEMS));
    }

    @Tool(description = "Sets one category on the given transactions, like a manual change in the app: no rule "
            + "is created and rules never change these transactions again. Omit categoryId to remove the "
            + "category. All or nothing: if one id is unknown, nothing changes. At most 200 ids.",
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = false))
    public AssignCategoriesResult categorizeTransactions(
            @ToolArg(description = "Transaction ids from searchTransactions") final List<Long> transactionIds,
            @ToolArg(description = "Category id from listCategories; omit to remove the category")
            final Optional<Long> categoryId) {
        return this.bookingService.assignCategories(McpArguments.ids(transactionIds), categoryId);
    }
}
