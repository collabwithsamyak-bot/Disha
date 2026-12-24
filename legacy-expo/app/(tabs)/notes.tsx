import React, { useState } from 'react';
import { View, Text, FlatList, TouchableOpacity, StyleSheet, TextInput, Alert } from 'react-native';
import { colors, spacing, borderRadius, typography, shadowMd } from '../../src/theme/tokens';
import { PaperCard, SketchButton } from '../../src/components/PaperCard';

export type Note = {
  id: string;
  title: string;
  content: string;
  updatedAt: string;
};

const STORAGE_KEY = 'disha_notes';

export default function NotesScreen() {
  const [notes, setNotes] = useState<Note[]>([]);
  const [newTitle, setNewTitle] = useState('');
  const [newContent, setNewContent] = useState('');

  const addNote = () => {
    if (!newTitle.trim()) {
      Alert.alert('Title required', 'Please enter a title for your note.');
      return;
    }
    const note: Note = {
      id: Date.now().toString(),
      title: newTitle.trim(),
      content: newContent.trim(),
      updatedAt: new Date().toLocaleDateString(),
    };
    setNotes([note, ...notes]);
    setNewTitle('');
    setNewContent('');
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify([note, ...notes]));
    } catch {
      // localStorage may not be available in all RN environments
    }
  };

  const deleteNote = (id: string) => {
    setNotes(notes.filter((n) => n.id !== id));
  };

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.headerTitle}>Notes</Text>
        <Text style={styles.headerSub}>Quick notes and study reminders</Text>
      </View>

      <View style={styles.noteCard}>
        <Text style={styles.noteCardLabel}>New Note</Text>
        <TextInput
          style={styles.titleInput}
          placeholder="Note title"
          value={newTitle}
          onChangeText={setNewTitle}
          maxLength={60}
        />
        <TextInput
          style={styles.contentInput}
          placeholder="Write something…"
          value={newContent}
          onChangeText={setNewContent}
          multiline
          numberOfLines={3}
        />
        <SketchButton
          variant="filled"
          onPress={addNote}
          style={styles.addButton}
          disabled={!newTitle.trim()}
        >
          Add Note
        </SketchButton>
      </View>

      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitle}>My Notes ({notes.length})</Text>
      </View>

      <FlatList
        data={notes}
        keyExtractor={(item) => item.id}
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.listContent}
        renderItem={({ item }) => (
          <TouchableOpacity style={styles.noteItem} activeOpacity={0.9}>
            <View style={styles.noteInfo}>
              <Text style={styles.noteTitle}>{item.title}</Text>
              <Text style={styles.noteMeta}>{item.content.slice(0, 60)}{item.content.length > 60 ? '…' : ''}</Text>
              <Text style={styles.noteDate}>{item.updatedAt}</Text>
            </View>
            <TouchableOpacity onPress={() => deleteNote(item.id)} activeOpacity={0.7}>
              <Text style={styles.deleteText}>🗑️</Text>
            </TouchableOpacity>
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
  noteCard: {
    backgroundColor: colors.paper,
    borderWidth: 2,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    marginHorizontal: spacing.lg,
    marginBottom: spacing.lg,
    ...shadowMd,
  },
  noteCardLabel: {
    ...typography.label,
    marginBottom: spacing.md,
  },
  titleInput: {
    ...typography.headingSmall,
    fontSize: 18,
    color: colors.ink,
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.md,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    marginBottom: spacing.sm,
  },
  contentInput: {
    ...typography.body,
    color: colors.inkMuted,
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.inkLight,
    borderRadius: borderRadius.md,
    marginBottom: spacing.md,
    textAlignVertical: 'top',
  },
  addButton: {
    alignSelf: 'flex-start',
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
  noteItem: {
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
  noteInfo: {
    flex: 1,
    gap: spacing.xs,
  },
  noteTitle: {
    ...typography.headingSmall,
    fontSize: 16,
    color: colors.ink,
  },
  noteMeta: {
    ...typography.bodySmall,
    color: colors.inkMuted,
    lineHeight: 18,
  },
  noteDate: {
    ...typography.caption,
    color: colors.inkLight,
  },
  deleteText: {
    fontSize: 20,
  },
});
