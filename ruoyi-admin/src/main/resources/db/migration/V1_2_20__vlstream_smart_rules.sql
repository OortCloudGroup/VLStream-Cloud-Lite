CREATE TABLE IF NOT EXISTS wvp_vlstream_smart_rules (
    device_row_id BIGINT NOT NULL PRIMARY KEY,
    snapshot_json LONGTEXT NOT NULL,
    received_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
