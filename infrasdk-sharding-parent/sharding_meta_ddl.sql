CREATE TABLE IF NOT EXISTS sharding_db_instance
(
    id
    BIGINT
    PRIMARY
    KEY
    AUTO_INCREMENT,
    instance_code
    VARCHAR
(
    64
) NOT NULL UNIQUE,
    jdbc_url VARCHAR
(
    512
) NOT NULL,
    username VARCHAR
(
    128
) NOT NULL,
    password VARCHAR
(
    256
) NOT NULL,
    pool_props_json TEXT,
    is_enabled TINYINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS sharding_db_name
(
    id
    BIGINT
    PRIMARY
    KEY
    AUTO_INCREMENT,
    db_code
    VARCHAR
(
    64
) NOT NULL,
    instance_code VARCHAR
(
    64
) NOT NULL,
    db_name VARCHAR
(
    128
) NOT NULL,
    db_index INT NOT NULL,
    is_enabled TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY uk_db_code
(
    db_code
),
    KEY idx_instance
(
    instance_code
)
    );

CREATE TABLE IF NOT EXISTS sharding_hash_rule
(
    id
    BIGINT
    PRIMARY
    KEY
    AUTO_INCREMENT,
    logic_table
    VARCHAR
(
    128
) NOT NULL,
    slot_algo VARCHAR
(
    64
) NOT NULL,
    db_mod INT NOT NULL,
    table_mod INT NOT NULL,
    db_expr VARCHAR
(
    128
) NOT NULL,
    table_expr VARCHAR
(
    128
) NOT NULL,
    table_suffix_fmt VARCHAR
(
    32
) NOT NULL,
    is_enabled TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY uk_logic
(
    logic_table
)
    );

CREATE TABLE IF NOT EXISTS sharding_list_rule
(
    id
    BIGINT
    PRIMARY
    KEY
    AUTO_INCREMENT,
    logic_table
    VARCHAR
(
    128
) NOT NULL,
    match_expr VARCHAR
(
    256
) NOT NULL,
    db_code VARCHAR
(
    64
) NOT NULL,
    table_suffix VARCHAR
(
    32
) NOT NULL,
    priority INT NOT NULL DEFAULT 100,
    is_enabled TINYINT NOT NULL DEFAULT 1,
    KEY idx_logic
(
    logic_table,
    priority
)
    );

CREATE TABLE IF NOT EXISTS sharding_rule
(
    id
    BIGINT
    PRIMARY
    KEY
    AUTO_INCREMENT,
    logic_table
    VARCHAR
(
    128
) NOT NULL UNIQUE,
    route_type VARCHAR
(
    16
) NOT NULL,
    shard_key_expr VARCHAR
(
    64
) NOT NULL,
    whitelist_enabled TINYINT NOT NULL DEFAULT 1,
    rule_ref_id BIGINT NOT NULL,
    is_enabled TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR
(
    256
),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    );
