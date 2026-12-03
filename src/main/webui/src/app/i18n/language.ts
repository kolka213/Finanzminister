export type Language = 'en' | 'de';

export const LANGUAGES: readonly Language[] = ['en', 'de'];
export const DEFAULT_LANGUAGE: Language = 'en';
export const LANGUAGE_STORAGE_KEY = 'finanzminister.language';

const LOCALES: Record<Language, string> = { en: 'en-US', de: 'de-DE' };

export function localeOf(language: Language): string {
  return LOCALES[language];
}

function asLanguage(value: string | null | undefined): Language | undefined {
  const primary = value?.toLowerCase().split('-')[0];
  return LANGUAGES.find((language) => language === primary);
}

function storedLanguage(): Language | undefined {
  try {
    return asLanguage(localStorage.getItem(LANGUAGE_STORAGE_KEY));
  } catch {
    return undefined;
  }
}

function browserLanguage(): Language | undefined {
  const preferred = navigator.languages?.length ? navigator.languages : [navigator.language];
  return preferred.map(asLanguage).find((language) => language !== undefined);
}

/** The user's choice from localStorage, otherwise the first supported browser language, otherwise English. */
export function detectLanguage(): Language {
  return storedLanguage() ?? browserLanguage() ?? DEFAULT_LANGUAGE;
}

export function storeLanguage(language: Language): void {
  try {
    localStorage.setItem(LANGUAGE_STORAGE_KEY, language);
  } catch {
    // Storage blocked (e.g. private mode): the choice then only lasts until the next reload.
  }
}
