-- MySQL 8.4. SHOW INDEX로 기존 인덱스를 확인하고 없는 테이블의 ALTER만 실행한다.
SET SESSION lock_wait_timeout = 5;
ALTER TABLE workout_history
    ADD INDEX idx_workout_user_timeline (user_id, deleted_at, started_at, id),
    ADD INDEX idx_workout_user_updated (user_id, updated_at, id),
    ALGORITHM=INPLACE, LOCK=NONE;
ALTER TABLE workout_template
    ADD INDEX idx_routine_user_updated (user_id, updated_at, id),
    ALGORITHM=INPLACE, LOCK=NONE;
-- 롤백은 이 변경에서 생성한 인덱스만 대상으로 한다.
-- ALTER TABLE workout_history DROP INDEX idx_workout_user_timeline, DROP INDEX idx_workout_user_updated, ALGORITHM=INPLACE, LOCK=NONE;
-- ALTER TABLE workout_template DROP INDEX idx_routine_user_updated, ALGORITHM=INPLACE, LOCK=NONE;
