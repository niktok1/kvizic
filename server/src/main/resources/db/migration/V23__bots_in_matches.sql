ALTER TABLE matches ADD COLUMN bots INT NULL;

UPDATE sessions
SET refresh_token_expires_at = refresh_token_expires_at + 5184000000,
    previous_refresh_token_expires_at = previous_refresh_token_expires_at + 5184000000;
