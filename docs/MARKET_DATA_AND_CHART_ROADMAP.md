# Tata XAUUSD Analyzer — Market Data & Chart

## Selected source
Tata uses Twelve Data's commodity aggregate symbol `XAU/USD` as the initial spot reference. Provider documentation lists Gold Spot / US Dollar, real-time commodity pricing, REST time-series candles, and minute-level data updates. This is an independent spot reference and is not guaranteed to match any MT5 broker's XAUUSD CFD quote.

## Implemented in Android
- `TwelveDataProvider.kt` requests `/time_series` for `XAU/USD`, maps the selected timeframe to Twelve Data intervals, parses OHLC candles, and sorts them oldest-to-newest.
- The dashboard accepts a Twelve Data API key and keeps it in app memory only; it is not committed to the repository or persisted. The user must re-enter it after restarting the app.
- Timeframe choices map to `1min`, `5min`, `15min`, `30min`, `1h`, `4h`, and `1day`.
- The app requests up to 250 candles and refreshes every 120 seconds (to stay below the advertised 800-request Basic daily allowance for a single continuously open session) while the dashboard is active.
- A native Compose canvas renders the most recent 90 real OHLC candles when data is received. The illustration remains only as a fallback before the first successful response.
- EMA/RSI/MACD/ATR analysis uses the downloaded spot candles when available, otherwise manually imported OHLC candles.
- The displayed quote is the close of the most recently returned candle, not a separate broker bid/ask quote.

## Limitations / next work
- API key and account entitlement are required. Check the user's Twelve Data plan, symbol access, request credits, and terms before relying on the feed. The current commodity listing displays Grow+ / Venture+ plan availability, so do not assume the free Basic plan includes XAU/USD commodity candles. The Basic individual plan is licensed for personal/internal use only, not for showing data to customers or public users of an app. REST commodity data is described as updating minutely; this implementation polls every 120 seconds and is not tick-by-tick streaming.
- API response and Android network connection have not yet been verified with the user's API key.
- GitHub Actions has not yet returned a workflow run for the latest commit, so APK compilation is not confirmed.
- The current native chart is a first real-data rendering, not yet a full TradingView-equivalent chart: pinch zoom and horizontal pan have been added; price/time axes, crosshair, candle selection, and robust stale/error states remain next.
- Do not put API keys in source code, GitHub commits, screenshots, or public issue reports.

## Data source and architecture references
- Twelve Data commodity documentation: https://twelvedata.com/commodities
- Commodity symbol and intraday coverage: https://twelvedata.com/exchanges/commodity?group=reference
- Twelve Data time-series endpoint: https://twelvedata.com/docs#time-series
- TechnicalAnalysis consumes OHLC only and never executes trades.
