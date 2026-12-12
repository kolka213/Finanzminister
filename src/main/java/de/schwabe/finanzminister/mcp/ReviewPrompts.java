package de.schwabe.finanzminister.mcp;

import io.quarkiverse.mcp.server.Prompt;
import io.quarkiverse.mcp.server.PromptArg;
import io.quarkiverse.mcp.server.PromptMessage;

/**
 * Ready-made MCP prompts that walk the model through a review with the Finanzminister tools.
 */
public class ReviewPrompts {

    @Prompt(description = "Review one month: categorize open transactions, link refunds to the expenses they paid "
            + "back, then summarize income, expenses, budgets and notable payments.")
    public PromptMessage reviewMonth(@PromptArg(description = "Month as YYYY-MM, e.g. 2026-11.") final String month) {
        return PromptMessage.withUserRole("""
                Review my finances for %1$s with the Finanzminister tools. Ask me before changing anything.

                1. Call listCategories and listAccounts so you know the ids.
                2. Call searchTransactions for %1$s with uncategorizedOnly=true. Propose a category for each \
                transaction as a table; after I confirm, call categorizeTransactions (one call per category). \
                If a counterparty recurs, offer a rule via suggestRule and only call createRule if I agree. \
                For recurring booking or reference texts without a usable counterparty, check a rule with \
                previewPatternRule and only call createPatternRule if I agree.
                3. Look at the large incoming payments of %1$s (searchTransactions for the month). For each one \
                that could pay back an expense I advanced, call findRefundCandidates and propose a link; after I \
                confirm, call linkRefund.
                4. Summarize the month with getCashflow (fromMonth and toMonth = %1$s) and getBudgets: income, \
                expenses, savings rate, budgets over their limit, and payments that stand out compared with \
                earlier months.
                """.formatted(month));
    }
}
