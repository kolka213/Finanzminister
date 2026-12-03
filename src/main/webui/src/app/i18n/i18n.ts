import { HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Language, detectLanguage, localeOf, storeLanguage } from './language';
import { DE } from './messages.de';
import { EN, Messages } from './messages.en';

export type Params = Record<string, string | number | null>;

const CATALOGS: Record<Language, Messages> = { en: EN, de: DE };

/** Error body the backend sends for handled errors. */
interface ApiError {
  code?: string;
  message?: string;
  params?: Record<string, string>;
}

/**
 * Translations for the UI. The language is fixed for the lifetime of the page: switching stores the choice and
 * reloads, so Angular's LOCALE_ID (dates, numbers, currency) always matches the texts.
 */
@Injectable({ providedIn: 'root' })
export class I18n {
  readonly language: Language = detectLanguage();
  readonly locale: string = localeOf(this.language);
  private readonly messages: Messages = CATALOGS[this.language];

  constructor() {
    document.documentElement.lang = this.language;
  }

  /** Text for a dotted key like "accounts.title"; unknown keys are returned as they are. */
  t(key: string, params: Params = {}): string {
    const text =
      (params['count'] === 1 ? this.lookup(`${key}_one`) : undefined) ?? this.lookup(key) ?? key;
    return this.fill(text, params);
  }

  /** Name of a category: translated for default categories (with a code), as stored for the user's own. */
  categoryName(name: string | null | undefined, code: string | null | undefined): string {
    return (
      (code ? this.lookup(`category.${code}`) : undefined) ?? name ?? this.t('common.uncategorized')
    );
  }

  /** Translated message of a backend error, falling back to its English message and then to the given key. */
  errorMessage(error: HttpErrorResponse, fallbackKey: string): string {
    const body: ApiError =
      typeof error.error === 'object' && error.error !== null ? error.error : {};
    const translated = body.code ? this.lookup(`error.${body.code}`) : undefined;
    return translated !== undefined
      ? this.fill(translated, body.params ?? {})
      : (body.message ?? this.t(fallbackKey));
  }

  setLanguage(language: Language): void {
    if (language !== this.language) {
      storeLanguage(language);
      location.reload();
    }
  }

  private fill(text: string, params: Params): string {
    return Object.entries(params).reduce(
      (result, [name, value]) => result.replaceAll(`{${name}}`, () => String(value ?? '')),
      text,
    );
  }

  private lookup(key: string): string | undefined {
    const value = key
      .split('.')
      .reduce<unknown>(
        (node, part) => (node as Record<string, unknown> | undefined)?.[part],
        this.messages,
      );
    return typeof value === 'string' ? value : undefined;
  }
}
