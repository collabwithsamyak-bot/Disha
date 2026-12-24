import React from 'react';
import { View, Text, FlatList, TouchableOpacity, StyleSheet } from 'react-native';
import { colors, spacing, borderRadius, typography, shadowMd, handDrawnSheet } from '../../src/theme/tokens';
import { PaperCard, SketchButton, SketchInput } from '../../src/components/PaperCard';
import { TapeSticker } from '../../src/components/PaperCard';
import { useRouter } from 'expo-router';

export type MockTest = {
  id: string;
  title: string;
  subtitle: string;
  icon: string;
  color: string;
  questions: number;
  duration: string;
  category: string;
  isLocked?: boolean;
};

const MOCK_TESTS: MockTest[] = [
  {
    id: 'jee-main-3',
    title: 'JEE Main Mock 3',
    subtitle: 'Full Syllabus · Paper 1',
    icon: '📝',
    color: colors.sage,
    questions: 90,
    duration: '180 min',
    category: 'JEE',
  },
  {
    id: 'neet-full',
    title: 'NEET Full Mock',
    subtitle: 'Biology & Chemistry Sectional',
    icon: '🧬',
    color: colors.terracotta,
    questions: 60,
    duration: '90 min',
    category: 'NEET',
  },
  {
    id: 'upsc-prelims',
    title: 'UPSC Prelims Test',
    subtitle: 'GS Paper 1 & CSAT',
    icon: '🏛️',
    color: colors.sageDark,
    questions: 100,
    duration: '120 min',
    category: 'UPSC',
  },
  {
    id: 'ssc-cgl',
    title: 'SSC CGL Tier 1',
    subtitle: 'Quant · Reasoning · English',
    icon: '📋',
    color: colors.ink,
    questions: 75,
    duration: '60 min',
    category: 'SSC',
  },
  {
    id: 'banking-po',
    title: 'Banking PO Mock',
    subtitle: 'Quantitative Aptitude',
    icon: '🏦',
    color: colors.terracotta,
    questions: 50,
    duration: '45 min',
    category: 'Banking',
    isLocked: true,
  },
  {
    id: 'gate-ee',
    title: 'GATE EE Mock',
    subtitle: 'Electrical Engineering',
    icon: '⚡',
    color: colors.sageDark,
    questions: 65,
    duration: '180 min',
    category: 'GATE',
    isLocked: true,
  },
];

export default function MockTestsScreen() {
  const router = useRouter();

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.headerTitle}>Mock Tests</Text>
        <Text style={styles.headerSub}>Pick your exam and start practicing</Text>
      </View>

      <View style={styles.searchCard}>
        <SketchInput
          placeholder="Search tests…"
          label="Search"
          value=""
          onChangeText={() => {}}
        />
      </View>

      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitle}>All Tests</Text>
        <TouchableOpacity style={styles.viewAll}>
          <Text style={styles.viewAllText}>View all →</Text>
        </TouchableOpacity>
      </View>

      <FlatList
        data={MOCK_TESTS}
        keyExtractor={(item) => item.id}
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.listContent}
        renderItem={({ item }) => (
          <TouchableOpacity
            style={[styles.testCard, { borderTopColor: item.color }]}
            activeOpacity={0.9}
            onPress={() => router.push('/test/[id]', { id: item.id })}
          >
            <View style={styles.testIconWrap}>
              <Text style={styles.testIcon}>{item.icon}</Text>
            </View>
            <View style={styles.testInfo}>
              <Text style={styles.testTitle}>{item.title}</Text>
              <Text style={styles.testSub}>{item.subtitle}</Text>
              <Text style={styles.testMeta}>
                {item.category} · {item.questions} questions · {item.duration}
              </Text>
            </View>
            <View style={styles.testLock}>
              {item.isLocked ? <Text style={styles.lockText}>🔒</Text> : <Text>▶</Text>}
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
  searchCard: {
    ...handDrawnSheet.card,
    marginHorizontal: spacing.lg,
    marginBottom: spacing.lg,
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: spacing.lg,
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
  listContent: {
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.xxl,
    gap: spacing.md,
  },
  testCard: {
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
  testIconWrap: {
    width: 56,
    height: 56,
    backgroundColor: colors.sageLight,
    borderRadius: borderRadius.md,
    alignItems: 'center',
    justifyContent: 'center',
  },
  testIcon: {
    fontSize: 28,
  },
  testInfo: {
    flex: 1,
    gap: spacing.xs,
  },
  testTitle: {
    ...typography.headingSmall,
    fontSize: 17,
    color: colors.ink,
  },
  testSub: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
  testMeta: {
    ...typography.caption,
    color: colors.inkLight,
  },
  testLock: {
    alignItems: 'center',
  },
  lockText: {
    fontSize: 24,
  },
});
