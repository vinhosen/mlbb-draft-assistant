import tokens from '../design-tokens/tokens.json';

/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{ts,tsx,js,jsx}'],
  theme: {
    extend: {
      colors: {
        tactical: {
          surface: tokens.colors.dark.surface,
          panel: tokens.colors.dark.panel,
          panelElevated: tokens.colors.dark.panelElevated,
          border: tokens.colors.dark.border,
          textHigh: tokens.colors.dark.textHigh,
          textMuted: tokens.colors.dark.textMuted,
          lightSurface: tokens.colors.light.surface,
          lightPanel: tokens.colors.light.panel,
          lightBorder: tokens.colors.light.border,
          crimson: tokens.colors.accent.crimson,
          crimsonDark: tokens.colors.accent.crimsonDark,
          blue: tokens.colors.accent.electricBlue,
          blueBright: tokens.colors.accent.electricBlueBright,
          synergy: tokens.colors.semantic.synergy,
          counter: tokens.colors.semantic.counter,
          warning: tokens.colors.semantic.warning,
          idle: tokens.colors.semantic.idle
        }
      },
      borderRadius: {
        sm: tokens.geometry.radiusSm,
        md: tokens.geometry.radiusMd,
        lg: tokens.geometry.radiusLg
      },
      fontFamily: {
        sans: tokens.typography.fontSans.split(',').map((f) => f.trim()),
        mono: tokens.typography.fontMono.split(',').map((f) => f.trim())
      }
    }
  },
  plugins: []
};
