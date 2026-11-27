export interface ParsedInput {
  values: number[];
  error: string | null;
}

/** Accepts integers separated by commas or whitespace; rejects everything else. */
export function parseInput(raw: string): ParsedInput {
  const tokens = raw
    .trim()
    .split(/[\s,]+/)
    .filter(Boolean);

  if (tokens.length === 0) {
    return { values: [], error: 'Enter an integer, e.g. 21 or 21, 26, 30.' };
  }
  if (tokens.length > 40) {
    return { values: [], error: 'Limit is 40 values per batch to keep the animation readable.' };
  }

  const values: number[] = [];
  for (const token of tokens) {
    if (!/^-?\d+$/.test(token)) {
      return { values: [], error: `"${token}" is not a valid integer.` };
    }
    const value = Number(token);
    if (!Number.isSafeInteger(value)) {
      return { values: [], error: `"${token}" is too large.` };
    }
    values.push(value);
  }

  const duplicates = values.filter((value, index) => values.indexOf(value) !== index);
  if (duplicates.length > 0) {
    return { values: [], error: `Duplicate value(s) detected: ${[...new Set(duplicates)].join(', ')}.` };
  }
  return { values, error: null };
}

export function randomValues(count = 7): number[] {
  const values = new Set<number>();
  while (values.size < count) {
    values.add(Math.floor(Math.random() * 89) + 10);
  }
  return [...values];
}
