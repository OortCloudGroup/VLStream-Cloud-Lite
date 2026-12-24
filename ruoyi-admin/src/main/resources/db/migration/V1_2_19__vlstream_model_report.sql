-- Separate from heartbeat snapshots so legacy writers cannot overwrite a full inventory.
CREATE TABLE IF NOT EXISTS wvp_vlstream_model_inventory (
    device_row_id BIGINT NOT NULL PRIMARY KEY,
    revision LONGTEXT NOT NULL,
    inventory_json LONGTEXT NOT NULL,
    received_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wvp_vlstream_model_receipt (
    device_row_id BIGINT NOT NULL,
    message_id VARCHAR(64) COLLATE utf8mb4_bin NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    reply_json LONGTEXT NOT NULL,
    received_at DATETIME NOT NULL,
    PRIMARY KEY (device_row_id, message_id),
    KEY idx_model_receipt_received (received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;