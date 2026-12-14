# Usage-stats polling instead of accessibility

Polling `UsageStatsManager` needs usage access, the overlay permission, a permanent notification and a battery exemption, and reacts in seconds. Rejected in docs/adr/0001-interception-mechanism.md; don't reintroduce it as a fallback.
