-- Access tokens carry this number: incrementing it revokes every token already issued.
ALTER TABLE users ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;
