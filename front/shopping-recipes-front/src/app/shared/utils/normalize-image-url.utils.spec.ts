import { normalizeImageUrl } from './normalize-image-url.utils';
import { describe, expect, it } from 'vitest';

describe('normalizeImageUrl', () => {
  it.each([null, undefined, '', '   '])('returns null for %j', (value) => {
    expect(normalizeImageUrl(value)).toBeNull();
  });

  it('removes surrounding spaces from a url', () => {
    expect(normalizeImageUrl('  https://exemple.com/tarte.jpg  ')).toBe(
      'https://exemple.com/tarte.jpg',
    );
  });
});
