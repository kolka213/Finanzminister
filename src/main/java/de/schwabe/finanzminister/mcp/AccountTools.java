package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.account.AccountDto;
import de.schwabe.finanzminister.account.AccountService;
import de.schwabe.finanzminister.category.CategoryDto;
import de.schwabe.finanzminister.category.CategoryResource;
import de.schwabe.finanzminister.common.ApplicationException;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.WrapBusinessError;
import java.util.List;

/**
 * MCP tools for the master data that other tools refer to by id: accounts and categories.
 */
@WrapBusinessError(ApplicationException.class)
public class AccountTools {

    private final AccountService accountService;
    private final CategoryResource categoryResource;

    public AccountTools(final AccountService accountService, final CategoryResource categoryResource) {
        this.accountService = accountService;
        this.categoryResource = categoryResource;
    }

    @Tool(description = "Lists the user's bank accounts with id, name, IBAN, bank format and the balance entered "
            + "by the user (if any).", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public Accounts listAccounts() {
        return new Accounts(this.accountService.listAll());
    }

    @Tool(description = "Lists all categories with id, name, code and kind. Kind INCOME and EXPENSE count in the "
            + "totals; kind TRANSFER marks transfers between the user's own accounts, which never count as income "
            + "or expense.", structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = true))
    public Categories listCategories() {
        return new Categories(this.categoryResource.listCategories());
    }

    /**
     * Structured tool results must be JSON objects, so lists are wrapped.
     */
    public record Accounts(List<AccountDto> accounts) {
    }

    public record Categories(List<CategoryDto> categories) {
    }
}
