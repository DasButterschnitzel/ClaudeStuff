// Brand palette. Day and evening (dark) variants of the felt table; tokens keep the brand yellow.

export interface Palette {
  background: string;
  felt: string;
  plate: string;
  trayFloor: string;
  rim: string;
  label: string;
  pill: string;
  ink: string;
  token: string;
  /** Multiplier on light intensities (evening mode is calmer). */
  light: number;
}

export const INK = '#172B30';
export const TOKEN_YELLOW = '#F4C84C';
export const OFF_WHITE = '#FBF7EE';

export const DAY: Palette = {
  background: '#E6E1D5',
  felt: '#3A5653',
  plate: '#45625E',
  trayFloor: '#2F4744',
  rim: OFF_WHITE,
  label: OFF_WHITE,
  pill: OFF_WHITE,
  ink: INK,
  token: TOKEN_YELLOW,
  light: 1,
};

export const EVENING: Palette = {
  background: '#0D1517',
  felt: '#213335',
  plate: '#293E40',
  trayFloor: '#1B2A2C',
  rim: '#D9D2C2',
  label: '#E6DFCF',
  pill: '#E6DFCF',
  ink: INK,
  token: TOKEN_YELLOW,
  light: 0.8,
};

export interface TierParams {
  maxDpr: number;
  shadows: boolean;
  segments: number;
  shadowMap: number;
}

export const FULL: TierParams = { maxDpr: 2, shadows: true, segments: 48, shadowMap: 1024 };
export const REDUCED: TierParams = { maxDpr: 1, shadows: false, segments: 20, shadowMap: 0 };
