import React from 'react';
import { View, Text, FlatList, TouchableOpacity, StyleSheet } from 'react-native';
import { colors, spacing, borderRadius, typography, shadowMd } from '../../src/theme/tokens';
import { PaperCard } from '../../src/components/PaperCard';

export type LibraryItem = {
  id: string;
  title: string;
  subtitle: string;
  type: 'pdf' | 'video' | 'note';
  icon: string;
  color: string;
  size?: string;
  duration?: string;
};

const LIBRARY: LibraryItem[] = [
  {
    id: 'l1',
    title: 'Physics — Motion in a Plane',
    subtitle: 'Chapter-wise notes',
    type: 'pdf',
    icon: '📄',
    color: colors.sage,
    size: '4.2 MB',
  },
  {
    id: 'l2',
    title: 'Organic Chemistry — Alcohols',
    subtitle: 'Video lecture · 42 min',
    type: 'video',
    icon: '▶️',
    color: colors.terracotta,
    duration: '42 min',
  },
  {
    id: 'l3',
    title: 'Biology — Cell Structure',
    subtitle: 'Chapter-wise notes',
    type: 'pdf',
    icon: '📄',
    color: colors.sageDark,
    size: '3.8 MB',
  },
  {
    id: 'l4',
    title: 'Quantitative Aptitude — Formulas',
    subtitle: 'Quick revision sheet',
    type: 'note',
    icon: '📋',
    color: colors.ink,
    size: '1.1 MB',
  },
  {
    id: 'l5',
    title: 'History — Modern India',
    subtitle: 'Video lecture · 58 min',
    type: 'video',
    icon: '▶️',
    color: colors.terracotta,
    duration: '58 min',
  },
  {
    id: 'l6',
    title: 'English — Grammar Rules',
    subtitle: 'Chapter-wise notes',
    type: 'pdf',
    icon: '📄',
    color: colors.sageDark,
    size: '2.9 MB',
  },
];

export default function LibraryScreen() {
  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.headerTitle}>Library</Text>
        <Text style={styles.headerSub}>Your study materials, all in one place</Text>
      </View>

      <View style={styles.filterRow}>
        <TouchableOpacity style={[styles.filterChip, styles.filterActive]} activeOpacity={0.85}>
          <Text style={styles.filterChipText}>All</Text>
        </TouchableOpacity>
        <TouchableOpacity style={styles.filterChip} activeOpacity={0.85}>
          <Text style={styles.filterChipText}>PDFs</Text>
        </TouchableOpacity>
        <TouchableOpacity style={styles.filterChip} activeOpacity={0.85}>
          <Text style={styles.filterChipText}>Videos</Text>
        </TouchableOpacity>
        <TouchableOpacity style={styles.filterChip} activeOpacity={0.85}>
          <Text style={styles.filterChipText}>Notes</Text>
        </TouchableOpacity>
      </View>

      <FlatList
        data={LIBRARY}
        keyExtractor={(item) => item.id}
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.listContent}
        renderItem={({ item }) => (
          <TouchableOpacity style={styles.libraryItem} activeOpacity={0.9}>
            <View style={[styles.itemIcon, { backgroundColor: item.color === colors.sage ? colors.sageLight : item.color === colors.terracotta ? '#E9D2C7' : '#D9D2CC' }]}>
              <Text style={styles.itemIconText}>{item.icon}</Text>
            </View>
            <View style={styles.itemInfo}>
              <Text style={styles.itemTitle}>{item.title}</Text>
              <Text style={styles.itemSub}>{item.subtitle}</Text>
            </View>
            <View style={styles.itemMeta}>
              {item.type === 'video' ? (
                <Text style={styles.itemMetaText}>{item.duration}</Text>
              ) : (
                <Text style={styles.itemMetaText}>{item.size}</Text>
              )}
            </View>
          </TouchableOpacity>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  header: {
    paddingTop: 50,
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.md,
  },
  headerTitle: {
    ...typography.headingLarge,
    color: colors.ink,
  },
  headerSub: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  filterRow: {
    flexDirection: 'row',
    gap: spacing.sm,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.lg,
  },
  filterChip: {
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.full,
    paddingVertical: spacing.xs,
    paddingHorizontal: spacing.md,
  },
  filterActive: {
    backgroundColor: colors.sage,
    borderColor: colors.sage,
  },
  filterChipText: {
    ...typography.bodySmall,
    color: '#FFFFFF',
    fontWeight: '600' as const,
  },
  listContent: {
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.xxl,
    gap: spacing.md,
  },
  libraryItem: {
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    ...shadowMd,
  },
  itemIcon: {
    width: 56,
    height: 56,
    borderRadius: borderRadius.md,
    alignItems: 'center',
    justifyContent: 'center',
  },
  itemIconText: {
    fontSize: 28,
  },
  itemInfo: {
    flex: 1,
    gap: spacing.xs,
  },
  itemTitle: {
    ...typography.headingSmall,
    fontSize: 16,
    color: colors.ink,
  },
  itemSub: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  itemMeta: {
    alignItems: 'flex-end',
  },
  itemMetaText: {
    ...typography.caption,
    color: colors.inkLight,
    backgroundColor: colors.paper,
    paddingHorizontal: spacing.sm,
    paddingVertical: 4,
    borderRadius: borderRadius.sm,
  },
});
