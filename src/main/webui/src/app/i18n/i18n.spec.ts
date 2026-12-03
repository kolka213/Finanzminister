import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { I18n } from './i18n';
import { LANGUAGE_STORAGE_KEY, detectLanguage } from './language';
import { DE } from './messages.de';
import { EN } from './messages.en';

function keys(node: object, prefix = ''): string[] {
  return Object.entries(node).flatMap(([key, value]) =>
    typeof value === 'string' ? [`${prefix}${key}`] : keys(value as object, `${prefix}${key}.`),
  );
}

function mockBrowserLanguages(languages: string[]): void {
  vi.spyOn(navigator, 'languages', 'get').mockReturnValue(languages);
}

describe('language detection', () => {
  afterEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('uses the first supported browser language', () => {
    mockBrowserLanguages(['fr-FR', 'de-AT', 'en-US']);
    expect(detectLanguage()).toBe('de');
  });

  it('falls back to English', () => {
    mockBrowserLanguages(['fr-FR', 'es']);
    expect(detectLanguage()).toBe('en');
  });

  it('prefers the stored choice over the browser', () => {
    mockBrowserLanguages(['de-DE']);
    localStorage.setItem(LANGUAGE_STORAGE_KEY, 'en');
    expect(detectLanguage()).toBe('en');
  });
});

describe('I18n', () => {
  let i18n: I18n;

  beforeEach(() => {
    localStorage.setItem(LANGUAGE_STORAGE_KEY, 'de');
    i18n = TestBed.inject(I18n);
  });

  afterEach(() => localStorage.clear());

  it('has the same keys in every language', () => {
    expect(keys(DE)).toEqual(keys(EN));
  });

  it('fills placeholders and picks the singular form', () => {
    expect(i18n.language).toBe('de');
    expect(i18n.locale).toBe('de-DE');
    expect(i18n.t('bookings.pageOf', { page: 2, pages: 5 })).toBe('Seite 2 von 5');
    expect(i18n.t('contracts.payments', { count: 1 })).toBe('1 Zahlung');
    expect(i18n.t('contracts.payments', { count: 4 })).toBe('4 Zahlungen');
  });

  it('translates default categories and keeps custom ones', () => {
    expect(i18n.categoryName('Lebensmittel', 'GROCERIES')).toBe('Lebensmittel');
    expect(i18n.categoryName('Hobby', null)).toBe('Hobby');
    expect(i18n.categoryName(null, null)).toBe('Ohne Kategorie');
  });

  it('translates backend errors by code and falls back to their message', () => {
    const known = new HttpErrorResponse({
      status: 400,
      error: {
        code: 'IMPORT_MISSING_COLUMN',
        message: 'Required column...',
        params: { column: 'Betrag' },
      },
    });
    const unknown = new HttpErrorResponse({
      status: 400,
      error: { code: 'NEW_CODE', message: 'Something new' },
    });
    const empty = new HttpErrorResponse({ status: 500 });
    expect(i18n.errorMessage(known, 'accounts.importFailed')).toBe(
      "Pflichtspalte 'Betrag' fehlt oder ist leer",
    );
    expect(i18n.errorMessage(unknown, 'accounts.importFailed')).toBe('Something new');
    expect(i18n.errorMessage(empty, 'accounts.importFailed')).toBe('Import fehlgeschlagen.');
  });
});
