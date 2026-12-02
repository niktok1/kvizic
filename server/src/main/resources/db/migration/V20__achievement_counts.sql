CREATE TABLE IF NOT EXISTS player_counts (
    player_id VARCHAR(36),
    count_id VARCHAR(32),
    times INT DEFAULT 0 NOT NULL,
    CONSTRAINT pk_player_counts PRIMARY KEY (player_id, count_id),
    CONSTRAINT fk_player_counts_player_id__id FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE ON UPDATE RESTRICT
);
