import { StyleSheet, TextStyle, ViewStyle } from 'react-native';

/**
 * Disha — LooseLeaf-inspired hand-drawn theme
 *
 * Palette: muted sage-mint, paper off-white, warm ink black,
 * soft earth accents. Everything has a slight hand-drawn feel via
 * border widths, slight borderRadius, and subtle shadow layers.
 */

export const colors = {
  // Backgrounds
  paper: '#F7F5F0',        // off-white paper card
  background: '#E8E3D9',   // warm desk surface
  surface: '#FFFFFF',

  // Ink / text
  ink: '#2E2A23',          // warm near-black for text
  inkMuted: '#6E665C',     // secondary text
  inkLight: '#A8A198',     // tertiary text / borders

  // Brand / accents
  sage: '#9DB8AE',         // LooseLeaf hero sage
  sageDark: '#7A8E87',
  sageLight: '#D3E3DB',

  terracotta: '#C98A6B',   // warm accent
  terracottaLight: '#E9D2C7',

  cream: '#FFF8EE',        // highlight card
  creamBorder: '#E9DCC0',

  // State
  success: '#6FA58A',
  warning: '#D9A441',
  danger: '#C96B6B',

  // Overlay
  overlay: 'rgba(46, 42, 35, 0.35)',
} as const;

export const spacing = {
  xs: 6,
  sm: 10,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 48,
} as const;

export const borderRadius = {
  sm: 6,
  md: 12,
  lg: 20,
  full: 9999,
} as const;

// "Hand-drawn" border: slightly thick, warm ink color
export const handDrawnBorder = {
  borderWidth: 2,
  borderColor: colors.inkLight,
  borderRadius: borderRadius.md,
} as const;

export const shadowSm = {
  shadowColor: '#000',
  shadowOffset: { width: 0, height: 2 },
  shadowOpacity: 0.10,
  shadowRadius: 4,
  elevation: 2,
} as const;

export const shadowMd = {
  shadowColor: '#000',
  shadowOffset: { width: 0, height: 4 },
  shadowOpacity: 0.14,
  shadowRadius: 8,
  elevation: 4,
} as const;

export const typography = {
  headingLarge: {
    fontSize: 34,
    fontWeight: '800' as const,
    color: colors.ink,
    letterSpacing: -0.5,
  } as TextStyle,
  headingMedium: {
    fontSize: 26,
    fontWeight: '700' as const,
    color: colors.ink,
  } as TextStyle,
  headingSmall: {
    fontSize: 20,
    fontWeight: '600' as const,
    color: colors.ink,
  } as TextStyle,
  body: {
    fontSize: 16,
    color: colors.ink,
    lineHeight: 22,
  } as TextStyle,
  bodySmall: {
    fontSize: 14,
    color: colors.inkMuted,
    lineHeight: 20,
  } as TextStyle,
  label: {
    fontSize: 14,
    fontWeight: '600' as const,
    color: colors.inkMuted,
    letterSpacing: 0.5,
    textTransform: 'uppercase' as const,
  } as TextStyle,
  caption: {
    fontSize: 12,
    color: colors.inkLight,
  } as TextStyle,
} as const;

export const handDrawnSheet = StyleSheet.create({
  paper: {
    backgroundColor: colors.paper,
    borderWidth: 2,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.lg,
    ...shadowMd,
  } as ViewStyle,
  card: {
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    ...shadowSm,
  } as ViewStyle,
  outlineButton: {
    backgroundColor: 'transparent',
    borderWidth: 2,
    borderColor: colors.ink,
    borderRadius: borderRadius.full,
    paddingVertical: 10,
    paddingHorizontal: 20,
    alignItems: 'center',
    justifyContent: 'center',
  } as ViewStyle,
  filledButton: {
    backgroundColor: colors.ink,
    borderRadius: borderRadius.full,
    paddingVertical: 10,
    paddingHorizontal: 20,
    alignItems: 'center',
    justifyContent: 'center',
  } as ViewStyle,
});

export default { colors, spacing, borderRadius, typography, handDrawnBorder, shadowSm, shadowMd, handDrawnSheet };
