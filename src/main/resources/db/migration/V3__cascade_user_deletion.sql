-- Deleting an account must not fail because it still owns tokens or role assignments.

ALTER TABLE role_user DROP CONSTRAINT role_user_user_id_fkey;
ALTER TABLE role_user ADD CONSTRAINT role_user_user_id_fkey
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

ALTER TABLE activation_tokens DROP CONSTRAINT activation_tokens_user_id_fkey;
ALTER TABLE activation_tokens ADD CONSTRAINT activation_tokens_user_id_fkey
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

ALTER TABLE password_reset_tokens DROP CONSTRAINT password_reset_tokens_user_id_fkey;
ALTER TABLE password_reset_tokens ADD CONSTRAINT password_reset_tokens_user_id_fkey
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

ALTER TABLE blacklisted_tokens DROP CONSTRAINT blacklisted_tokens_user_id_fkey;
ALTER TABLE blacklisted_tokens ADD CONSTRAINT blacklisted_tokens_user_id_fkey
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;
