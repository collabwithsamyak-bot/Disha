import React from 'react';
import { View, Text, ScrollView, TouchableOpacity, StyleSheet } from 'react-native';
import { colors, spacing, borderRadius, typography, handDrawnSheet, shadowMd } from '../../src/theme/tokens';

export type FeatureCard = {
  title: string;
  subtitle: string;
  icon: string;
  color: string;
};

const FEATURES: FeatureCard[] = [
  {
    title: 'Mock Tests',
    subtitle: 'JEE · NEET · UPSC · SSC',
    icon: '📝',
    color: colors.sage,
  },
  {
    title: 'Video Lectures',
    subtitle: 'Learn from top educators',
    icon: '▶️',
    color: colors.terracotta,
  },
  {
    title: 'PDF Notes',
    subtitle: 'Chapter-wise study material',
    icon: '📄',
    color: colors.ink,
  },
  {
    title: 'All India Rank',
    subtitle: 'See where you stand',
    icon: '📊',
    color: colors.sageDark,
  },
];

export default function HomeScreen() {
  return (
    <ScrollView showsVerticalScrollIndicator={false} style={styles.scrollView}>
      <View style={styles.welcomeCard}>
        <View style={styles.welcomeHeader}>
          <Text style={styles.welcomeTitle}>Good morning, Arjun 👋</Text>
          <Text style={styles.welcomeSub}>Ready to ace your next exam?</Text>
        </View>
        <View style={styles.welcomeActions}>
          <TouchableOpacity style={[styles.pill, styles.pillPrimary]}>
            <Text style={styles.pillText}>Start a mock test</Text>
          </TouchableOpacity>
          <TouchableOpacity style={[styles.pill, styles.pillOutline]}>
            <Text style={styles.pillText}>Browse library</Text>
          </TouchableOpacity>
        </View>
      </View>

      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitle}>Today's focus</Text>
        <TouchableOpacity style={styles.viewAll}>
          <Text style={styles.viewAllText}>View all →</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.featuresGrid}>
        {FEATURES.map((feature) => (
          <TouchableOpacity
            key={feature.title}
            style={[styles.featureCard, { borderTopColor: feature.color }]}
            activeOpacity={0.9}
          >
            <View style={styles.featureIcon}>
              <Text style={styles.featureIconText}>{feature.icon}</Text>
            </View>
            <Text style={styles.featureTitle}>{feature.title}</Text>
            <Text style={styles.featureSub}>{feature.subtitle}</Text>
          </TouchableOpacity>
        ))}
      </View>

      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitle}>Upcoming exams</Text>
        <TouchableOpacity style={styles.viewAll}>
          <Text style={styles.viewAllText}>View all →</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.examsList}>
        <TouchableOpacity style={styles.examCard} activeOpacity={0.9}>
          <View style={styles.examMeta}>
            <Text style={styles.examDate}>Jan 15, 2025 · 10:00 AM</Text>
            <Text style={styles.examTag}>JEE Main · Mock 3</Text>
          </View>
          <Text style={styles.examTitle}>Full Syllabus Test — Paper 1</Text>
          <Text style={styles.examSub}>90 questions · 180 min</Text>
        </TouchableOpacity>

        <TouchableOpacity style={styles.examCard} activeOpacity={0.9}>
          <View style={styles.examMeta}>
            <Text style={styles.examDate}>Jan 22, 2025 · 2:00 PM</Text>
            <Text style={styles.examTag}>NEET · Full Mock</Text>
          </View>
          <Text style={styles.examTitle}>Biology & Chemistry — Sectional</Text>
          <Text style={styles.examSub}>60 questions · 90 min</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.footerNote}>
        <Text style={styles.footerText}>Disha · Built for your success</Text>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  scrollView: {
    flex: 1,
    backgroundColor: colors.background,
  },
  welcomeCard: {
    backgroundColor: colors.paper,
    borderWidth: 2,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    marginBottom: spacing.lg,
    ...shadowMd,
  },
  welcomeHeader: {
    gap: spacing.xs,
  },
  welcomeTitle: {
    ...typography.headingLarge,
    color: colors.ink,
  },
  welcomeSub: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  welcomeActions: {
    flexDirection: 'row',
    gap: spacing.sm,
    marginTop: spacing.md,
  },
  pill: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.full,
    gap: spacing.xs,
  },
  pillPrimary: {
    backgroundColor: colors.ink,
  },
  pillOutline: {
    backgroundColor: 'transparent',
    borderWidth: 2,
    borderColor: colors.ink,
  },
  pillText: {
    color: '#FFFFFF',
    fontWeight: '600' as const,
    fontSize: 14,
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: spacing.md,
  },
  sectionTitle: {
    ...typography.headingMedium,
    color: colors.ink,
  },
  viewAll: {
    padding: spacing.xs,
  },
  viewAllText: {
    ...typography.bodySmall,
    color: colors.sageDark,
    fontWeight: '600' as const,
  },
  featuresGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: spacing.md,
    marginBottom: spacing.lg,
  },
  featureCard: {
    flex: 1,
    minWidth: 150,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    ...shadowMd,
  },
  featureIcon: {
    width: 44,
    height: 44,
    backgroundColor: colors.sageLight,
    borderRadius: borderRadius.md,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.sm,
  },
  featureIconText: {
    fontSize: 24,
  },
  featureTitle: {
    ...typography.headingSmall,
    fontSize: 17,
    color: colors.ink,
    marginBottom: spacing.xs,
  },
  featureSub: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  examsList: {
    gap: spacing.sm,
    marginBottom: spacing.lg,
  },
  examCard: {
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    gap: spacing.md,
    ...shadowMd,
  },
  examMeta: {
    gap: spacing.xs,
  },
  examDate: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  examTag: {
    ...typography.caption,
    color: colors.sageDark,
  },
  examTitle: {
    ...typography.headingSmall,
    fontSize: 16,
    color: colors.ink,
    marginBottom: spacing.xs,
  },
  examSub: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  footerNote: {
    alignItems: 'center',
    paddingVertical: spacing.md,
  },
  footerText: {
    ...typography.caption,
    color: colors.inkLight,
  },
});
