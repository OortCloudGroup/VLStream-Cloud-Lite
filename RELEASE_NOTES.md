# VLStream WVP Lite v1.0.15

## Release highlights

- Add `POST /vlstream/device/{deviceRowId}/unclaim`: the signed-in user releases a claimed device in one transaction, resetting it to the default tenant and clearing the claim audit columns, then rerunning the sharing and category cleanup so another tenant can reclaim with the original factory tag; unclaiming devices owned by other users or tenants returns 403.
- The factory claim secret can now be provisioned once on a trusted build machine through an optional git-ignored `vlstream-factory.properties` classpath file (`vlstream.factory.claim-secret`), and the bundled `tools/create-device-claim.mjs` issuer reads the same file; the explicit `VLSTREAM_DEVICE_CLAIM_SECRET` environment variable still works and public releases build from a clean checkout without the file.
- Maintenance release on top of v1.0.14's claimer-filtered device list and v1.0.13's factory device claim codes, EHome Linux startup, tenant-mode configuration, and shared RTSP preview pulls; no new Flyway migration is introduced and the schema lineage remains through `V1_2_18`.
- Re-apply the public release boundary: keep the VLStream release identity, environment-driven sanitized defaults, and the historical SQL snapshot, local SDK database, and anonymous RTSP test endpoint out of the public package.

The default administrator is `admin / 123456`; change the password immediately after the first login. The default deployment contains MySQL, Redis, EMQX, ZLMediaKit, and WVP as separate services. Firmware/OTA storage is optional and must be configured with the operator's own MinIO-compatible endpoint and credentials. Existing databases upgrade through immutable Flyway migrations at startup; fresh installs initialize from the sanitized SQL.

EHome devices still need a reachable `EHOME_PUBLIC_HOST` and applicable native SDK permissions. ISUP and Dahua native SDK integrations stay disabled in the default Compose deployment (`DAHUA_ENABLED=false`, native ISUP SDK off) and are not verified as supported Linux deployment paths.
