package de.schwabe.finanzminister.common;

/**
 * Stable error codes returned to clients. The message is the English default text; clients can translate the code.
 * Placeholders like {@code {column}} are filled from the exception's parameters.
 */
public enum ErrorCode {

    ACCOUNT_NOT_FOUND("Account not found"),
    ACCOUNT_IBAN_EXISTS("An account with this IBAN already exists"),
    BOOKING_NOT_FOUND("Transaction not found"),
    BOOKING_ID_NOT_FOUND("Transaction {id} not found"),
    CATEGORY_NOT_FOUND("Category not found"),
    BUDGET_NOT_FOUND("Budget not found"),
    BUDGET_EXPENSE_CATEGORY_ONLY("Budgets can only be set for expense categories"),
    SAVINGS_GOAL_NOT_FOUND("Savings goal not found"),
    INVALID_DATE("Invalid date"),
    IMPORT_NO_FILE("Please select a file"),
    IMPORT_EMPTY_FILE("The file is empty"),
    IMPORT_UNREADABLE_FILE("The file could not be read"),
    IMPORT_MISSING_COLUMN("Required column '{column}' is missing or empty"),
    IMPORT_INVALID_AMOUNT("Invalid amount: {value}"),
    IMPORT_INVALID_DATE("Invalid date: {value}"),
    IMPORT_NOT_SPARKASSE("The file is not a Sparkasse export in CSV-CAMT V2 format"),
    IMPORT_NOT_TRADE_REPUBLIC("The file is not a Trade Republic transaction export"),
    IMPORT_NOT_VR_BANK("The file is not a VR Bank CSV export"),
    IMPORT_NOT_SPARKASSE_CREDIT_CARD("The file is not a Sparkasse credit card CSV export"),
    IMPORT_FORMAT_MISSING("No import format is configured for this account"),
    PRICE_PROVIDER_NOT_CONFIGURED("No price provider is configured"),
    PRICE_PROVIDER_KEY_MISSING("Please enter an API key"),
    REFUND_LINK_NOT_FOUND("Refund link not found"),
    REFUND_LINK_NEEDS_BOTH_SIDES("A refund link needs at least one expense and one refund"),
    REFUND_LINK_TRANSFER("Transfers between your own accounts cannot be linked as refunds"),
    REFUND_BOOKING_ALREADY_LINKED("A transaction is already linked to another refund"),
    TOO_MANY_IDS("At most 200 transactions per call"),
    EMPTY_ID("Transaction ids must not be empty"),
    TOO_MANY_MONTHS("At most 120 months per call"),
    RULE_NOT_FOUND("Rule not found"),
    NO_RULE_DERIVABLE("No rule can be derived from this transaction"),
    RULE_TRANSFER_REFUND_LINKED(
            "The rule would turn refund-linked transactions into transfers; remove their refund links first"),
    RULE_DEFAULT_READ_ONLY("Only an admin can delete default rules"),
    USER_NOT_FOUND("User not found"),
    USERNAME_EXISTS("A user with this name already exists"),
    USER_DELETE_SELF("You cannot delete your own user"),
    WRONG_PASSWORD("The current password is wrong");

    private final String defaultMessage;

    ErrorCode(final String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getDefaultMessage() {
        return this.defaultMessage;
    }
}
