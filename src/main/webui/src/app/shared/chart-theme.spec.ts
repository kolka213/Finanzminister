import { escapeHtml } from './chart-theme';

describe('escapeHtml', () => {
  it('escapes markup so tooltip texts cannot inject HTML', () => {
    expect(escapeHtml(`<img src=x onerror="alert('x')">&`)).toBe(
      '&lt;img src=x onerror=&quot;alert(&#39;x&#39;)&quot;&gt;&amp;',
    );
  });

  it('leaves plain text unchanged', () => {
    expect(escapeHtml('Lebensmittel & Drogerie')).toBe('Lebensmittel &amp; Drogerie');
    expect(escapeHtml('Miete')).toBe('Miete');
  });
});
