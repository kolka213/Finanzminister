package de.schwabe.finanzminister.portfolio.price;

import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.Optional;

/**
 * The current user's market data provider and API key (bring your own key).
 */
@ApplicationScoped
public class PriceProviderService {

    /** Characters of the API key shown to recognize it; shorter keys are not shown at all. */
    private static final int HINT_LENGTH = 4;
    private static final int MIN_KEY_LENGTH_FOR_HINT = 12;

    private final PriceProviderSettingRepository settingRepository;
    private final CurrentUser currentUser;

    public PriceProviderService(final PriceProviderSettingRepository settingRepository,
            final CurrentUser currentUser) {
        this.settingRepository = settingRepository;
        this.currentUser = currentUser;
    }

    public PriceProviderStatus status() {
        return this.settingRepository.findByUser(this.currentUser.id())
                .map(setting -> new PriceProviderStatus(setting.getProvider(), this.hint(setting.getApiKey()),
                        setting.getLastRefreshAt().orElse(null), setting.getLastError().orElse(null)))
                .orElse(PriceProviderStatus.NONE);
    }

    /**
     * Stores the provider and, if given, a new API key. A new user needs a key.
     */
    @Transactional
    public PriceProviderStatus save(final SavePriceProviderRequest request) {
        final Optional<String> apiKey = Optional.ofNullable(request.apiKey())
                .map(String::strip)
                .filter(key -> !key.isEmpty());
        this.settingRepository.findByUser(this.currentUser.id())
                .ifPresentOrElse(setting -> {
                    setting.setProvider(request.provider());
                    apiKey.ifPresent(setting::setApiKey);
                }, () -> this.settingRepository.persist(new PriceProviderSetting(this.currentUser.reference(),
                        request.provider(), apiKey.orElseThrow(
                                () -> new BadRequestMessageException(ErrorCode.PRICE_PROVIDER_KEY_MISSING)))));
        return this.status();
    }

    @Transactional
    public void delete() {
        this.settingRepository.findByUser(this.currentUser.id()).ifPresent(this.settingRepository::delete);
    }

    private String hint(final String apiKey) {
        return Optional.of(apiKey)
                .filter(key -> key.length() >= MIN_KEY_LENGTH_FOR_HINT)
                .map(key -> "…" + key.substring(key.length() - HINT_LENGTH))
                .orElse("…");
    }
}
