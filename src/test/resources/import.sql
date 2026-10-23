ALTER TABLE notification ADD CONSTRAINT fk_notification_comment FOREIGN KEY (comment_id) REFERENCES feed_comment (id);
CREATE INDEX idx_feed_user_created_at ON feed (user_id, created_at);
