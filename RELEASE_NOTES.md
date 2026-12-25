# VLStream WVP Lite v1.0.16

## Release highlights

- Registered devices now report their full AI model inventory and smart-rule cards through `aiBiz/modelReport` on connect, reconnect, and rule or execution-state changes; full inventories are stored per device and content type, separate from the legacy weight heartbeat snapshots, with revision-ordered processing, receipt reuse for retries, and stale, conflicting, or invalid payloads keeping the previous snapshot.
- Smart-rule reports carry the firmware's complete rule cards plus saved instances and cannot unload weights; empty inventories are explicit confirmations, offline or unconfirmed reconnects keep history only, and rule receipts distinguish card and instance counts. New idempotent Flyway migrations `V1_2_19` and `V1_2_20` add the inventory, receipt, and smart-rule tables; reporting never changes device online state or tenant ownership.
- System information collection in the WVP backend now reuses resources and is throttled, reducing per-tick overhead of the system info timer task.
- Maintenance release on top of v1.0.15's device unclaim and factory claim-secret provisioning, v1.0.14's claimer-filtered device list, and v1.0.13's factory device claim codes, EHome Linux startup, tenant-mode configuration, and shared RTSP preview pulls; the schema lineage advances through `V1_2_20`.
- Re-apply the public release boundary: keep the VLStream release identity, environment-driven sanitized defaults, and the historical SQL snapshot, local SDK database, and anonymous RTSP test endpoint out of the public package.

The default administrator is `admin / 123456`; change the password immediately after the first login. The default deployment contains MySQL, Redis, EMQX, ZLMediaKit, and WVP as separate services. Firmware/OTA storage is optional and must be configured with the operator's own MinIO-compatible endpoint and credentials. Existing databases upgrade through immutable Flyway migrations at startup; fresh installs initialize from the sanitized SQL.

EHome devices still need a reachable `EHOME_PUBLIC_HOST` and applicable native SDK permissions. ISUP and Dahua native SDK integrations stay disabled in the default Compose deployment (`DAHUA_ENABLED=false`, native ISUP SDK off) and are not verified as supported Linux deployment paths.
