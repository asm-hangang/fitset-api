ALTER TABLE notification ADD CONSTRAINT fk_notification_comment FOREIGN KEY (comment_id) REFERENCES feed_comment (id);
