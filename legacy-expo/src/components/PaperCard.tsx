import React from 'react';
import { StyleSheet, View, Text, TouchableOpacity, TextInput } from 'react-native';
import { colors, spacing, borderRadius, typography, shadowSm } from '../theme/tokens';
import { sketchInput, sketchButton, sketchButtonFilled, tapeColors } from '../theme/sketch';

/**
 * PaperCard — LooseLeaf-style paper card with hand-drawn border and layer shadow
 */
export type PaperCardProps = {
  children: React.ReactNode;
  elevation?: 'sm' | 'md';
  padding?: number;
  backgroundColor?: string;
  style?: any;
};
export function PaperCard({ children, elevation = 'md', padding, backgroundColor = colors.paper, style }: PaperCardProps) {
  return (
    <View style={[
      styles.paperCard,
      elevation === 'md' ? shadowSm : styles.paperCardSm,
      { backgroundColor, padding },
      style,
    ]}>
      {children}
    </View>
  );
}

/**
 * TapeSticker — decorative tape strip accent (LooseLeaf motif)
 */
export type TapeStickerProps = {
  color?: keyof typeof tapeColors;
  width?: number;
  height?: number;
  style?: any;
};
export function TapeSticker({ color = 'sage', width = 24, height = 80, style }: TapeStickerProps) {
  return (
    <View style={[{ backgroundColor: tapeColors[color], width, height, borderRadius: borderRadius.sm, borderWidth: 1.5, borderColor: colors.inkLight, opacity: 0.85 }, style]} />
  );
}

/**
 * SketchButton — hand-drawn outline button
 */
export type SketchButtonProps = {
  children: React.ReactNode;
  onPress: () => void;
  variant?: 'outline' | 'filled';
  disabled?: boolean;
  style?: any;
  labelStyle?: any;
};
export function SketchButton({ children, onPress, variant = 'outline', disabled, style, labelStyle }: SketchButtonProps) {
  return (
    <TouchableOpacity
      onPress={onPress}
      disabled={disabled}
      activeOpacity={0.85}
      style={[
        variant === 'filled' ? sketchButtonFilled : sketchButton,
        disabled && { opacity: 0.5, borderColor: colors.inkLight },
        style,
      ]}
    >
      <Text style={[{ color: variant === 'filled' ? '#FFFFFF' : colors.ink, fontWeight: '600' as const, fontSize: 14 }, disabled && { color: colors.inkLight }, labelStyle]}>
        {children}
      </Text>
    </TouchableOpacity>
  );
}

/**
 * SketchInput — hand-drawn text input
 */
export type SketchInputProps = {
  value: string;
  onChangeText: (text: string) => void;
  placeholder?: string;
  label?: string;
  secureTextEntry?: boolean;
  keyboardType?: string;
  error?: boolean;
  style?: any;
};
export function SketchInput({ value, onChangeText, placeholder, label, secureTextEntry, keyboardType, error, style }: SketchInputProps) {
  return (
    <View style={[styles.inputWrapper, style]}>
      {label && (
        <Text style={[styles.inputLabel, error && { color: colors.danger }]}>
          {label}
        </Text>
      )}
      <TextInput
        style={[
          sketchInput,
          error && { borderColor: colors.danger },
        ] as any}
        value={value}
        onChangeText={onChangeText}
        placeholder={placeholder}
        secureTextEntry={secureTextEntry}
        keyboardType={keyboardType}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  paperCard: {
    backgroundColor: colors.paper,
    borderWidth: 2,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.lg,
  } as any,
  paperCardSm: {
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.10,
    shadowRadius: 4,
    elevation: 2,
  } as any,
  inputWrapper: {
    gap: spacing.xs,
    marginBottom: spacing.md,
  },
  inputLabel: {
    ...typography.label,
  },
});
