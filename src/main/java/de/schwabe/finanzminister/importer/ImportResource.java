package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.common.ErrorCode;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

@Path("/accounts/{accountId}/import")
@Tag(name = "Accounts")
public class ImportResource {

    private final ImportService importService;

    public ImportResource(final ImportService importService) {
        this.importService = importService;
    }

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public ImportResult importBookings(@PathParam("accountId") final long accountId,
            @RestForm("file") final FileUpload file) {
        final FileUpload upload = Optional.ofNullable(file)
                .orElseThrow(() -> new ImportException(ErrorCode.IMPORT_NO_FILE));
        try (InputStream input = Files.newInputStream(upload.uploadedFile())) {
            return this.importService.importFile(accountId, input);
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
