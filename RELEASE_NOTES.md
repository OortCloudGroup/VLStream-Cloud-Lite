# VLStream WVP Lite v1.0.14

## Release highlights

- The device list can be filtered to the signed-in user's claimable devices with `mine=true`: claimed rows carry a `claimedByMe` flag while the underlying claimer ID stays excluded from API responses.
- Claim ownership is pinned to the signed-in identity with regression tests: first registration records the signed-in tenant and user, and a first cross-tenant claim on a default-tenant device is verified against the session user.
- Maintenance release on top of v1.0.13's factory device claim codes, EHome Linux startup, tenant-mode configuration, and shared RTSP preview pulls; no new Flyway migration is introduced and the schema lineage remains through `V1_2_18`.
- Re-apply the public release boundary: keep the VLStream release identity, environment-driven sanitized defaults, and the historical SQL snapshot, local SDK database, and anonymous RTSP test endpoint out of the public package.

The default administrator is `admin / 123456`; change the password immediately after the first login. The default deployment contains MySQL, Redis, EMQX, ZLMediaKit, and WVP as separate services. Firmware/OTA storage is optional and must be configured with the operator's own MinIO-compatible endpoint and credentials. Existing databases upgrade through immutable Flyway migrations at startup; fresh installs initialize from the sanitized SQL.

EHome devices still need a reachable `EHOME_PUBLIC_HOST` and applicable native SDK permissions. ISUP and Dahua native SDK integrations stay disabled in the default Compose deployment (`DAHUA_ENABLED=false`, native ISUP SDK off) and are not verified as supported Linux deployment paths.
