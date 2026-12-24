import React from 'react';
import { View, Text, FlatList, TouchableOpacity, StyleSheet } from 'react-native';
import { colors, spacing, borderRadius, typography, shadowMd } from '../../src/theme/tokens';
import { PaperCard } from '../../src/components/PaperCard';

export type Result = {
  id: string;
  test: string;
  date: string;
  score: number;
  total: number;
  percentile: string;
  rank: string;
  color: string;
};

const RESULTS: Result[] = [
  {
    id: 'r1',
    test: 'JEE Main Mock 3',
    date: 'Jan 15, 2025',
    score: 72,
    total: 90,
    percentile: '88th',
    rank: '12,450',
    color: colors.sage,
  },
  {
    id: 'r2',
    test: 'NEET Full Mock',
    date: 'Jan 22, 2025',
    score: 48,
    total: 60,
    percentile: '92nd',
    rank: '8,320',
    color: colors.terracotta,
  },
  {
    id: 'r3',
    test: 'UPSC Prelims GS 1',
    date: 'Feb 1, 2025',
    score: 68,
    total: 100,
    percentile: '76th',
    rank: '45,100',
    color: colors.sageDark,
  },
];

export default function ResultsScreen() {
  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.headerTitle}>Results</Text>
        <Text style={styles.headerSub}>Track your progress over time</Text>
      </View>

      <View style={styles.summaryRow}>
        <View style={[styles.summaryCard, { borderTopColor: colors.sage }]}>
          <Text style={styles.summaryLabel}>Average Score</Text>
          <Text style={styles.summaryValue}>62.7%</Text>
        </View>
        <View style={[styles.summaryCard, { borderTopColor: colors.terracotta }]}>
          <Text style={styles.summaryLabel}>Best Percentile</Text>
          <Text style={styles.summaryValue}>92nd</Text>
        </View>
        <View style={[styles.summaryCard, { borderTopColor: colors.sageDark }]}>
          <Text style={styles.summaryLabel}>Tests Taken</Text>
          <Text style={styles.summaryValue}>{RESULTS.length}</Text>
        </View>
      </View>

      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitle}>Test History</Text>
      </View>

      <FlatList
        data={RESULTS}
        keyExtractor={(item) => item.id}
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.listContent}
        renderItem={({ item }) => (
          <TouchableOpacity style={styles.resultCard} activeOpacity={0.9}>
            <View style={styles.resultIconWrap}>
              <Text style={styles.resultIcon}>{item.color === colors.sage ? '📝' : item.color === colors.terracotta ? '🧬' : '🏛️'}</Text>
            </View>
            <View style={styles.resultInfo}>
              <Text style={styles.resultTitle}>{item.test}</Text>
              <Text style={styles.resultMeta}>{item.date}</Text>
            </View>
            <View style={styles.resultScore}>
              <View style={styles.scoreNumberWrap}>
                <Text style={styles.scoreNumber}>{item.score}</Text>
                <Text style={styles.scoreSlash}>/{item.total}</Text>
              </View>
              <View style={styles.scoreDetails}>
                <Text style={styles.percentile}>{item.percentile} percentile</Text>
                <Text style={styles.rank}>Rank #{item.rank}</Text>
              </View>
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
  summaryRow: {
    flexDirection: 'row',
    gap: spacing.md,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.lg,
  },
  summaryCard: {
    flex: 1,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    ...shadowMd,
  },
  summaryLabel: {
    ...typography.label,
  },
  summaryValue: {
    ...typography.headingLarge,
    fontSize: 24,
    color: colors.ink,
    marginTop: spacing.xs,
  },
  sectionHeader: {
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.md,
  },
  sectionTitle: {
    ...typography.headingMedium,
    color: colors.ink,
  },
  listContent: {
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.xxl,
    gap: spacing.md,
  },
  resultCard: {
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: spacing.md,
    ...shadowMd,
  },
  resultIconWrap: {
    width: 56,
    height: 56,
    backgroundColor: colors.sageLight,
    borderRadius: borderRadius.md,
    alignItems: 'center',
    justifyContent: 'center',
  },
  resultIcon: {
    fontSize: 28,
  },
  resultInfo: {
    flex: 1,
    gap: spacing.xs,
  },
  resultTitle: {
    ...typography.headingSmall,
    fontSize: 16,
    color: colors.ink,
  },
  resultMeta: {
    ...typography.caption,
    color: colors.inkLight,
  },
  resultScore: {
    alignItems: 'flex-end',
    gap: spacing.xs,
  },
  scoreNumberWrap: {
    flexDirection: 'row',
    alignItems: 'baseline',
  },
  scoreNumber: {
    ...typography.headingLarge,
    fontSize: 28,
    color: colors.ink,
    fontWeight: '800' as const,
  },
  scoreSlash: {
    ...typography.bodySmall,
    color: colors.inkMuted,
    marginLeft: 2,
  },
  scoreDetails: {
    gap: spacing.xs,
  },
  percentile: {
    ...typography.body,
    color: colors.sageDark,
    fontWeight: '600' as const,
  },
  rank: {
    ...typography.caption,
    color: colors.inkLight,
  },
});
