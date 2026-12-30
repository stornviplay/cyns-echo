# Pulse Mode Uses Live Bluetooth HR First, Health Connect as Fallback

**Pulse Mode** stays strictly offline by checking **Live Bluetooth HR** first for real-time workout accuracy, falling back to **Health Connect** for passive local sync (e.g., Fitbit Air via Google Health), and falling back to **Random Mix** when no recent heart-rate reading is available.

## Considered Options

- **Health Connect only:** Rejected — passive sync lags behind rapid heart-rate changes during workouts.
- **Live Bluetooth HR only:** Rejected — requires manual broadcast pairing every session, leaving casual users with no passive option.
