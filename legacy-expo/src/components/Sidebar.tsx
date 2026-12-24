import React from 'react';
import { StyleSheet, View, Text, TouchableOpacity, Dimensions } from 'react-native';
import { colors, spacing, borderRadius, typography, handDrawnSheet, shadowMd } from '../theme/tokens';

const { width } = Dimensions.get('window');

// LooseLeaf sidebar-01 width (narrow paper strip)
export const SIDEBAR_WIDTH = 260;

export type SidebarItem = {
  key: string;
  label: string;
  icon: React.ReactNode;
  route?: string;
};

export type SidebarProps = {
  items: SidebarItem[];
  activeKey: string;
  onItemPress: (route: string) => void;
  userName?: string;
  className?: string;
};

/**
 * Sidebar-01 — LooseLeaf-inspired hand-drawn paper sidebar.
 * Narrow paper strip on the left with icon + label items.
 * Active item is highlighted on a cream card.
 */
export function Sidebar({ items, activeKey, onItemPress, userName, className }: SidebarProps) {
  return (
    <View style={[handDrawnSheet.paper, { width: SIDEBAR_WIDTH }, className]}>
      {/* Header — user profile chip on paper */}
      <View style={styles.header}>
        <View style={styles.avatar}>
          {userName ? userName.charAt(0).toUpperCase() : 'D'}
        </View>
        <View style={styles.userInfo}>
          <Text style={styles.userName}>{userName ?? 'Student'}</Text>
          <Text style={styles.userSub}>disha.app</Text>
        </View>
      </View>

      <View style={styles.divider} />

      {/* Navigation items */}
      <View style={styles.navList}>
        {items.map((item) => {
          const isActive = item.key === activeKey;
          return (
            <TouchableOpacity
              key={item.key}
              style={[styles.navItem, isActive && styles.navItemActive]}
              activeOpacity={0.85}
              onPress={() => {
                if (item.route) {
                  onItemPress(item.route);
                }
              }}
            >
              <View style={[styles.iconWrap, isActive && styles.iconWrapActive]}>{item.icon}</View>
              <Text style={[styles.navLabel, isActive && styles.navLabelActive]}>
                {item.label}
              </Text>
            </TouchableOpacity>
          );
        })}
      </View>

      <View style={styles.divider} />

      {/* Footer — settings / logout */}
      <View style={styles.footer}>
        <TouchableOpacity style={styles.footerItem} activeOpacity={0.85}>
          <Text style={styles.footerLabel}>Settings</Text>
        </TouchableOpacity>
        <TouchableOpacity style={styles.footerItem} activeOpacity={0.85}>
          <Text style={styles.footerLabel}>Sign out</Text>
        </TouchableOpacity>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  header: {
    padding: spacing.lg,
    paddingBottom: spacing.md,
    alignItems: 'center',
    flexDirection: 'row',
    gap: spacing.sm,
  },
  avatar: {
    width: 34,
    height: 34,
    backgroundColor: colors.sage,
    borderRadius: borderRadius.full,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
    borderColor: colors.inkLight,
  },
  userInfo: {
    flex: 1,
  },
  userName: {
    ...typography.headingSmall,
    fontSize: 15,
  },
  userSub: {
    ...typography.caption,
    color: colors.sageDark,
  },
  divider: {
    height: 1.5,
    backgroundColor: colors.inkLight,
    marginHorizontal: spacing.sm,
    marginVertical: spacing.sm,
    opacity: 0.5,
  },
  navList: {
    gap: spacing.xs,
    paddingHorizontal: spacing.sm,
  },
  navItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.md,
    backgroundColor: 'transparent',
  },
  navItemActive: {
    backgroundColor: colors.cream,
    borderWidth: 1.5,
    borderColor: colors.creamBorder,
  },
  iconWrap: {
    width: 26,
    height: 26,
    alignItems: 'center',
    justifyContent: 'center',
  },
  iconWrapActive: {
    backgroundColor: colors.sage,
    borderRadius: borderRadius.sm,
  },
  navLabel: {
    ...typography.body,
    fontSize: 15,
    color: colors.inkMuted,
  },
  navLabelActive: {
    color: colors.ink,
    fontWeight: '600' as const,
  },
  footer: {
    padding: spacing.md,
    gap: spacing.xs,
  },
  footerItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingVertical: spacing.xs,
    paddingHorizontal: spacing.sm,
    borderRadius: borderRadius.sm,
  },
  footerLabel: {
    ...typography.bodySmall,
    color: colors.inkMuted,
  },
});

export default Sidebar;
