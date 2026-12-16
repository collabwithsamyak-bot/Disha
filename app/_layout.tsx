import React from 'react';
import { View, Text, TouchableOpacity, Platform } from 'react-native';
import { Stack, Slot, useRouter } from 'expo-router';
import { Sidebar, SIDEBAR_WIDTH } from '../src/components/Sidebar';
import { colors, spacing, borderRadius, typography } from '../src/theme/tokens';

const SIDEBAR_ITEMS = [
  { key: 'home', label: 'Home', icon: <Text>🏠</Text>, route: '/' },
  { key: 'tests', label: 'Mock Tests', icon: <Text>📝</Text>, route: '/(tabs)/tests' },
  { key: 'library', label: 'Library', icon: <Text>📚</Text>, route: '/(tabs)/library' },
  { key: 'results', label: 'Results', icon: <Text>📊</Text>, route: '/(tabs)/results' },
  { key: 'notes', label: 'Notes', icon: <Text>📄</Text>, route: '/(tabs)/notes' },
];

export default function RootLayout() {
  return (
    <Stack>
      <Stack.Screen options={{ headerShown: false, gestureEnabled: false }}>
        {() => <AppLayout />}
      </Stack.Screen>
    </Stack>
  );
}

export function AppLayout() {
  const router = useRouter();

  const handleItemPress = (route: string) => {
    router.replace(route);
  };

  return (
    <View style={styles.container}>
      <Sidebar
        items={SIDEBAR_ITEMS}
        activeKey="home"
        userName="Arjun"
        onItemPress={handleItemPress}
      />

      <View style={styles.content}>
        <View style={styles.topBar}>
          <TouchableOpacity style={styles.menuButton} activeOpacity={0.8}>
            <Text style={styles.menuIcon}>☰</Text>
          </TouchableOpacity>
          <Text style={styles.pageTitle}>Disha</Text>
          <View style={styles.spacer} />
          <TouchableOpacity style={styles.notifButton} activeOpacity={0.8}>
            <Text style={styles.notifBadge}>2</Text>
          </TouchableOpacity>
        </View>

        <View style={styles.scrollView}>
          <Slot />
        </View>
      </View>
    </View>
  );
}

const styles = {
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  content: {
    flex: 1,
  },
  topBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingTop: Platform.OS === 'android' ? 24 : 10,
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.lg,
    backgroundColor: colors.background,
  },
  menuButton: {
    padding: 8,
    alignItems: 'center',
    justifyContent: 'center',
  },
  menuIcon: {
    fontSize: 24,
    color: colors.ink,
  },
  pageTitle: {
    ...typography.headingMedium,
    color: colors.ink,
  },
  spacer: {
    width: 44,
  },
  notifButton: {
    position: 'relative',
    alignItems: 'center',
    justifyContent: 'center',
  },
  notifBadge: {
    position: 'absolute',
    top: 2,
    right: 2,
    backgroundColor: colors.terracotta,
    borderRadius: 10,
    width: 16,
    height: 16,
    alignItems: 'center',
    justifyContent: 'center',
  },
  scrollView: {
    flex: 1,
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.xxl,
  },
} as any;
