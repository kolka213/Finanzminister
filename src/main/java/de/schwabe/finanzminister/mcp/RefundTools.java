package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.refund.RefundCandidates;
import de.schwabe.finanzminister.refund.RefundLinkDto;
import de.schwabe.finanzminister.refund.RefundService;
import de.schwabe.finanzminister.refund.SaveRefundLinkRequest;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import java.util.List;

/**
 * MCP tools to link expenses paid in advance with the refunds that paid them back.
 */
@McpToolErrors
public class RefundTools {

    private static final String LINKS = "A refund link groups expenses paid in advance with the transfers that paid "
            + "them back (any number on each side). Linked amounts net out of income and expenses; a remainder keeps "
            + "counting. Transfers between own accounts cannot be linked; a transaction belongs to at most one link.";

    private final RefundService refundService;

    public RefundTools(final RefundService refundService) {
        this.refundService = refundService;
    }

    @Tool(description = "Finds unlinked transactions within 60 days of the given one that could belong to the same "
            + "refund link, plus suggestedBookingIds: a combination whose amounts match exactly. " + LINKS,
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = true))
    public RefundCandidates findRefundCandidates(
            @ToolArg(description = "Transaction id (expense or refund)") final long transactionId) {
        return this.refundService.candidates(transactionId);
    }

    @Tool(description = "Shows a refund link with its transactions, the sums of expenses and refunds, the netted "
            + "amount and the remainder (refunds minus expenses).", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public RefundLinkDto getRefundLink(@ToolArg(description = "Refund link id (refundLinkId)") final long linkId) {
        return this.refundService.get(linkId);
    }

    @Tool(description = "Creates a refund link from at least one expense and one refund. " + LINKS,
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = false, destructiveHint = false))
    public RefundLinkDto linkRefund(
            @ToolArg(description = "Ids of all expenses and refunds of the link") final List<Long> transactionIds) {
        return this.refundService.create(new SaveRefundLinkRequest(McpArguments.ids(transactionIds)));
    }

    @Tool(description = "Replaces the transactions of a refund link; transactions left out are unlinked.",
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = false))
    public RefundLinkDto updateRefundLink(@ToolArg(description = "Refund link id") final long linkId,
            @ToolArg(description = "Ids of all expenses and refunds the link should have")
            final List<Long> transactionIds) {
        return this.refundService.update(linkId, new SaveRefundLinkRequest(McpArguments.ids(transactionIds)));
    }

    @Tool(description = "Removes a refund link; its transactions count fully again.", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = false, destructiveHint = true))
    public Removed removeRefundLink(@ToolArg(description = "Refund link id") final long linkId) {
        this.refundService.delete(linkId);
        return new Removed("Refund link " + linkId + " removed");
    }

    public record Removed(String message) {
    }
}
