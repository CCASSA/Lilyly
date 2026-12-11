# Offline primary moon phases

Lilyly bundles the four primary phases from the [U.S. Naval Observatory Astronomical Applications Department](https://aa.usno.navy.mil/data/MoonPhases), 2024 through 2036 inclusive in Universal Time. Source: [Astronomical Applications API, Phases of the Moon](https://aa.usno.navy.mil/data/api.html), one yearly response such as [2026](https://aa.usno.navy.mil/api/moon/phases/year?year=2026). The versioned Kotlin table holds 643 ordered event times at the source's minute precision. Phase order starts with Last Quarter and repeats.

The app converts each event instant to the device time zone and displays it using the device's time format. A late-night Universal Time event can land on another date locally. No location, network connection or account is needed. Dates outside the bundled range still use a mean-cycle estimate; no clock time is shown for them.

The illustrated moon interpolates between primary phases within the table. It is not a calculated illumination percentage or a prediction of local orientation, moonrise, altitude, weather, or visibility. Personal reflections are unaffected by the source upgrade.

To update the table, retrieve the yearly API responses, verify counts and order, convert each date/time to Unix epoch minutes with zero offset, check phase order across year boundaries, and update tests for the table count and known local time conversions. For example, the 1 February 2026 full moon at 22:09 Universal Time falls on 2 February at 00:09 in Africa/Windhoek.
