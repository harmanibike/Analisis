# Tata XAUUSD Analyzer — Market Data & Chart Roadmap

## Target
Build an Android chart experience similar to TradingView without scraping TradingView or pretending that another provider's quote is the user's MT5 broker quote.

## Important source distinction
- TradingView-like chart is the presentation layer, not the source of market data.
- XAU/USD spot from a data vendor may differ from the XAUUSD CFD quote shown by the user's MT5 broker because liquidity, spread, contract specification, and price construction can differ.
- MT5 Android does not expose a supported public API for another Android app to read its live chart directly.
- Do not label a feed live until its symbol, timestamp, update cadence, delay, and stale-data behavior have been validated.

## Candidate data providers
1. **Twelve Data** — candidate for XAU/USD REST candles and price streaming. Its documentation lists precious metals, time-series candles, and WebSocket price events. WebSocket availability depends on plan; its Forex API support page says redistribution via API requires a separate licensing agreement. Verify the current plan, XAU/USD entitlement, delay, and personal-use/display rights before production.
2. **OANDA v20** — candidate if the user has an eligible OANDA account. Its API supports pricing and historical candles, but it is OANDA pricing, not the user's MT5 broker pricing. Account eligibility and API access are required.

No provider is selected as the production source yet. Do not hard-code API keys into the repository or APK. Keep credentials out of GitHub; use a secure user-provided configuration flow or a small private backend if a provider's terms require server-side access.

## Recommended app architecture
- MarketDataProvider: common interface for quote and OHLC requests.
- TwelveDataProvider / OandaProvider: separate provider adapters, enabled only after credentials and licensing are confirmed.
- CandleRepository: fetches historical OHLC by timeframe, stores a bounded local cache, and refreshes the active candle.
- MarketDataStatus: source name, symbol, timestamp, declared delay, connection state, stale flag, and last error.
- TechnicalAnalysis: consumes real OHLC candles only; never calculate signals from a single spot quote or demo candles.
- Chart: TradingView Lightweight Charts (Apache-2.0) embedded in a local Android WebView is a candidate for interactive pan/zoom/crosshair and timeframe controls. Another option is a native Compose chart. The charting library does not provide market data.

## Implementation sequence
1. Confirm the desired feed is XAU/USD spot or the exact XAUUSD CFD feed from the user's MT5 broker.
2. Verify provider instrument symbol, historical interval support, streaming entitlement, rate limits, delay, and license.
3. Implement provider adapter and API-key configuration without committing secrets.
4. Replace the illustrative candlestick preview with actual OHLC candles and visible source/timestamp.
5. Recompute EMA/RSI/MACD/ATR from the selected timeframe's real candle history.
6. Add robust states: connecting, connected, delayed, stale, market closed, quota exceeded, invalid key, and offline.
7. Verify on a real Android device and confirm GitHub Actions produces an installable APK.

## Current repository status
- Existing ExternalMarketData.kt requests a spot quote from api.goldprice.dev; this endpoint and its field contract have not been independently verified. Treat it as experimental.
- The current chart remains a demo illustration; timeframe buttons do not yet load real candles.
- Imported/manual OHLC data can feed the existing technical-analysis engine, but external quote data is not yet connected to that engine.
- Dashboard wording has been changed to avoid claiming that an unverified response is a confirmed live feed.
- APK build status is not yet verified.
