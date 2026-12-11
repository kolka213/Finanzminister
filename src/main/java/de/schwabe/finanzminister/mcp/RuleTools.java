package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.rule.CreatedRule;
import de.schwabe.finanzminister.rule.RuleDto;
import de.schwabe.finanzminister.rule.RuleProposal;
import de.schwabe.finanzminister.rule.RuleService;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import java.util.List;

/**
 * MCP tools for categorization rules. Rules are only created on explicit request: categorizeTransactions never
 * creates one.
 */
@McpToolErrors
public class RuleTools {

    private final RuleService ruleService;

    public RuleTools(final RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @Tool(description = "Lists the categorization rules: the user's own rules and the shared default rules, with "
            + "field, match type, pattern, category and priority.", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public Rules listRules() {
        return new Rules(this.ruleService.listAll());
    }

    @Tool(description = "Proposes the rule that would be derived from a transaction (usually its counterparty name; "
            + "for PayPal and similar providers the merchant in the reference text) and counts how many of the "
            + "user's transactions it would match. Saves nothing; show the proposal to the user before calling "
            + "createRule.", structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = true))
    public RuleProposal suggestRule(@ToolArg(description = "Id of the transaction.") final long transactionId) {
        return this.ruleService.propose(transactionId);
    }

    @Tool(description = "Creates the rule that suggestRule proposes for a transaction, assigning the given "
            + "category, and recategorizes all of the user's transactions that were not categorized by hand. If an "
            + "identical rule already exists, its category is changed and previousCategoryName names the old one. "
            + "Only call this after the user agreed to the rule.", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = false, destructiveHint = false))
    public CreatedRule createRule(@ToolArg(description = "Id of the transaction the rule is derived from.")
            final long transactionId,
            @ToolArg(description = "Id of the category the rule assigns (see listCategories).") final long categoryId) {
        return this.ruleService.createFromBooking(transactionId, categoryId);
    }

    /**
     * Structured tool results must be JSON objects, so lists are wrapped.
     */
    public record Rules(List<RuleDto> rules) {
    }
}
