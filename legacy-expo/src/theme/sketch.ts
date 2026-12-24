import { StyleSheet, TextStyle, ViewStyle } from 'react-native';
import { colors, spacing, borderRadius } from './tokens';

/**
 * Disha — Extended LooseLeaf-inspired hand-drawn theme
 *
 * Adds LooseLeaf-specific design language:
 * - Tape/sticker accents
 * - Paper layer effects
 * - Sketch-style input fields
 * - Hand-drawn component borders
 */

export const tapeColors = {
  sage: '#9DB8AE',
  terracotta: '#C98A6B',
  cream: '#FFF8EE',
  ink: '#2E2A23',
} as const;

export const sketchBorder = {
  borderWidth: 2,
  borderColor: colors.inkLight,
  borderRadius: borderRadius.md,
} as const;

export const tapeStrip = (color = tapeColors.sage, width = 24, height = 100): ViewStyle => ({
  backgroundColor: color,
  width,
  height,
  borderRadius: borderRadius.sm,
  borderWidth: 1.5,
  borderColor: colors.inkLight,
  opacity: 0.85,
}) as ViewStyle;

export const paperLayer = (offset: number = 4): ViewStyle => ({
  shadowColor: '#000',
  shadowOffset: { width: 0, height: offset },
  shadowOpacity: 0.14,
  shadowRadius: 8,
  elevation: 4,
  transform: [{ translateY: offset }],
}) as ViewStyle;

export const sketchInput = {
  borderWidth: 2,
  borderColor: colors.inkLight,
  borderRadius: borderRadius.md,
  paddingVertical: spacing.sm,
  paddingHorizontal: spacing.md,
  backgroundColor: colors.surface,
  shadowColor: '#000',
  shadowOffset: { width: 0, height: 2 },
  shadowOpacity: 0.10,
  shadowRadius: 4,
  elevation: 2,
} as ViewStyle;

export const sketchInputFocused = {
  borderColor: colors.sage,
  borderWidth: 2.5,
} as ViewStyle;

export const sketchButton = {
  borderWidth: 2,
  borderColor: colors.ink,
  borderRadius: borderRadius.full,
  paddingVertical: spacing.sm,
  paddingHorizontal: spacing.lg,
  alignItems: 'center',
  justifyContent: 'center',
  backgroundColor: 'transparent',
} as ViewStyle;

export const sketchButtonFilled = {
  backgroundColor: colors.ink,
  borderWidth: 2,
  borderColor: colors.ink,
  borderRadius: borderRadius.full,
  paddingVertical: spacing.sm,
  paddingHorizontal: spacing.lg,
  alignItems: 'center',
  justifyContent: 'center',
} as ViewStyle;

export const shadowSm = {
  shadowColor: '#000',
  shadowOffset: { width: 0, height: 2 },
  shadowOpacity: 0.10,
  shadowRadius: 4,
  elevation: 2,
} as ViewStyle;

export const shadowLg = {
  shadowColor: '#000',
  shadowOffset: { width: 0, height: 8 },
  shadowOpacity: 0.18,
  shadowRadius: 16,
  elevation: 8,
} as ViewStyle;

export default { tapeColors, sketchBorder, tapeStrip, paperLayer, sketchInput, sketchInputFocused, sketchButton, sketchButtonFilled, shadowSm, shadowLg };
