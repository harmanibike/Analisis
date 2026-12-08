# Tata XAUUSD Analyzer

A native Android application for XAUUSD chart analysis.

## Current milestone
- Native Android app using Kotlin and Jetpack Compose.
- Dark trading dashboard with timeframe selection.
- Clearly labeled demo chart (not live broker prices).
- No direct MT5 Android account integration is claimed.
- GitHub Actions workflow builds a debug APK.

## Data-source strategy
The MetaTrader 5 Android app does not expose an official public API for another Android app to read its live chart or account data. The app therefore starts with manual price/candle input and chart screenshot import. An optional external market-data provider can be integrated later; its quote may differ from the user's broker quote.

## Build
The GitHub Actions workflow builds `app-debug.apk` on pushes and manual dispatch.

## Package
`com.harmanibike.xauanalyzer`

## Disclaimer
Analysis outputs are informational estimates, not guarantees or personalized financial advice. The app does not place trades.
