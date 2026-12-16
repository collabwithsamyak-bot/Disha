import React, { useState, useCallback } from 'react';
import { View, Text, FlatList, TouchableOpacity, StyleSheet, Alert } from 'react-native';
import { colors, spacing, borderRadius, typography, shadowMd } from '../../../src/theme/tokens';
import { PaperCard, SketchButton } from '../../../src/components/PaperCard';
import { useRouter } from 'expo-router';

export type Question = {
  id: string;
  text: string;
  options: string[];
  correctIndex: number;
  explanation?: string;
};

const SAMPLE_QUESTIONS: Question[] = [
  {
    id: 'q1',
    text: 'What is the capital of India?',
    options: ['Mumbai', 'New Delhi', 'Kolkata', 'Chennai'],
    correctIndex: 1,
    explanation: 'New Delhi is the capital of India.',
  },
  {
    id: 'q2',
    text: 'Which planet is known as the Red Planet?',
    options: ['Venus', 'Mars', 'Jupiter', 'Saturn'],
    correctIndex: 1,
    explanation: 'Mars appears red due to iron oxide on its surface.',
  },
  {
    id: 'q3',
    text: 'Who wrote the Indian national anthem?',
    options: ['Bankim Chandra Chattopadhyay', 'Rabindranath Tagore', 'Sarojini Naidu', 'Subramania Bharati'],
    correctIndex: 1,
    explanation: 'Jana Gana Mana was written by Rabindranath Tagore.',
  },
];

export default function TestPlayerScreen() {
  const router = useRouter();
  const { id } = router.getParams() as { id?: string };
  const [currentIndex, setCurrentIndex] = useState(0);
  const [selected, setSelected] = useState<number | null>(null);
  const [submitted, setSubmitted] = useState(false);
  const [score, setScore] = useState(0);

  const question = SAMPLE_QUESTIONS[currentIndex];
  const isLast = currentIndex === SAMPLE_QUESTIONS.length - 1;

  const handleSelect = useCallback((index: number) => {
    setSelected(index);
  }, []);

  const handleNext = useCallback(() => {
    if (selected === null) {
      Alert.alert('Select an option', 'Please choose an answer before continuing.');
      return;
    }
    if (selected === question.correctIndex) {
      setScore(score + 1);
    }
    setSubmitted(false);
    setSelected(null);
    setCurrentIndex((i) => (i + 1 < SAMPLE_QUESTIONS.length ? i + 1 : i));
  }, [selected, question.correctIndex, score]);

  const handleFinish = useCallback(() => {
    if (selected === null) {
      Alert.alert('Select an option', 'Please choose an answer before finishing.');
      return;
    }
    if (selected === question.correctIndex) {
      setScore(score + 1);
    }
    router.push('/results', { score, total: SAMPLE_QUESTIONS.length });
  }, [selected, question.correctIndex, score, router]);

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.headerTitle}>{`Test ${id ?? 'Mock Test'}`}</Text>
        <Text style={styles.headerSub}>Question {currentIndex + 1} of {SAMPLE_QUESTIONS.length}</Text>
      </View>

      <View style={styles.progressWrap}>
        <View style={styles.progressTrack}>
          <View style={[styles.progressFill, { width: `${((currentIndex + 1) / SAMPLE_QUESTIONS.length) * 100}%` }]} />
        </View>
        <Text style={styles.progressText}>{`${Math.round(((currentIndex + 1) / SAMPLE_QUESTIONS.length) * 100)}%`}</Text>
      </View>

      <View style={styles.questionCard}>
        <View style={styles.questionNumber}>Q{currentIndex + 1}</View>
        <Text style={styles.questionText}>{question.text}</Text>
      </View>

      <View style={styles.optionsList}>
        {question.options.map((option, i) => (
          <TouchableOpacity
            key={option}
            style={[
              styles.optionCard,
              selected === i && styles.optionSelected,
              submitted && selected === i && i === question.correctIndex && styles.optionCorrect,
              submitted && selected === i && i !== question.correctIndex && styles.optionWrong,
            ]}
            activeOpacity={0.9}
            onPress={() => !submitted && handleSelect(i)}
          >
            <View style={styles.optionLetter}>{String.fromCharCode(65 + i)}</View>
            <Text style={[styles.optionText, selected === i && { fontWeight: '700' as const }]}>{option}</Text>
          </TouchableOpacity>
        ))}
      </View>

      {submitted && question.explanation && (
        <View style={styles.explanationCard}>
          <Text style={styles.explanationTitle}>Explanation</Text>
          <Text style={styles.explanationText}>{question.explanation}</Text>
        </View>
      )}

      <View style={styles.actions}>
        {isLast ? (
          <SketchButton
            variant="filled"
            onPress={handleFinish}
            disabled={!selected && !submitted}
            style={styles.finishButton}
          >
            Finish Test
          </SketchButton>
        ) : (
          <SketchButton
            variant="filled"
            onPress={handleNext}
            disabled={!selected && !submitted}
            style={styles.nextButton}
          >
            {submitted ? 'Next Question' : 'Select Answer'}
          </SketchButton>
        )}
      </View>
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
  progressWrap: {
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.lg,
    alignItems: 'center',
  },
  progressTrack: {
    width: '100%',
    height: 8,
    backgroundColor: colors.inkLight,
    borderRadius: 4,
    overflow: 'hidden',
    marginBottom: spacing.xs,
  },
  progressFill: {
    height: 8,
    backgroundColor: colors.sage,
    borderRadius: 4,
  },
  progressText: {
    ...typography.bodySmall,
    color: colors.sageDark,
    fontWeight: '600' as const,
  },
  questionCard: {
    backgroundColor: colors.paper,
    borderWidth: 2,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    marginHorizontal: spacing.lg,
    marginBottom: spacing.lg,
    ...shadowMd,
  },
  questionNumber: {
    ...typography.label,
    color: colors.sageDark,
    marginBottom: spacing.xs,
  },
  questionText: {
    ...typography.headingMedium,
    color: colors.ink,
    lineHeight: 30,
  },
  optionsList: {
    paddingHorizontal: spacing.lg,
    gap: spacing.sm,
    marginBottom: spacing.lg,
  },
  optionCard: {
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
  optionSelected: {
    borderColor: colors.sage,
    borderWidth: 2,
    backgroundColor: colors.sageLight,
  },
  optionCorrect: {
    borderColor: colors.success,
    borderWidth: 2,
    backgroundColor: '#E8F5E9',
  },
  optionWrong: {
    borderColor: colors.danger,
    borderWidth: 2,
    backgroundColor: '#FFEBEE',
  },
  optionLetter: {
    width: 28,
    height: 28,
    backgroundColor: colors.inkLight,
    borderRadius: borderRadius.full,
    alignItems: 'center',
    justifyContent: 'center',
  },
  optionText: {
    ...typography.body,
    color: colors.ink,
    flex: 1,
  },
  explanationCard: {
    backgroundColor: colors.cream,
    borderWidth: 1.5,
    borderColor: colors.creamBorder,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    marginHorizontal: spacing.lg,
    marginBottom: spacing.lg,
  },
  explanationTitle: {
    ...typography.headingSmall,
    fontSize: 15,
    color: colors.ink,
    marginBottom: spacing.xs,
  },
  explanationText: {
    ...typography.body,
    color: colors.inkMuted,
    lineHeight: 22,
  },
  actions: {
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.xxl,
  },
  nextButton: {
    flex: 1,
  },
  finishButton: {
    flex: 1,
  },
});
