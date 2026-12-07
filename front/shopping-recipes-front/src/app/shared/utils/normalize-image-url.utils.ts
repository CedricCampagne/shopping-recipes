export const IMAGE_URL_MAX_LENGTH = 500;

// https://… ou /images/… (sans '..'), avec espaces tolérés autour
export const IMAGE_URL_PATTERN =
  /^\s*(https:\/\/\S+|\/images\/(?!.*\.\.)[A-Za-z0-9_./-]+)\s*$/;


export function normalizeImageUrl(value: string | null | undefined): string | null {
    const trimmed = value?.trim();
    return trimmed ? trimmed : null;
}