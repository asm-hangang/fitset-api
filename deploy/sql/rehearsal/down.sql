-- Dedicated MySQL session with writers stopped. DDL commits per statement. Stop on error.
SET SESSION lock_wait_timeout=5;
DROP VIEW workout_exercise_set_history, workout_exercise_history, workout_history;
ALTER TABLE workout_heart_rate ADD COLUMN id BINARY(16) NULL FIRST;
UPDATE workout_heart_rate h LEFT JOIN rehearsal_hr_ids b USING(workout_id) SET h.id=COALESCE(b.id,UUID_TO_BIN(UUID()));
ALTER TABLE workout_heart_rate MODIFY id BINARY(16) NOT NULL, DROP PRIMARY KEY, ADD PRIMARY KEY(id), ADD UNIQUE KEY uk_workout_heart_rate_workout(workout_id);
DROP TABLE rehearsal_hr_ids;
SET SESSION foreign_key_checks=0;
ALTER TABLE workout
    DROP FOREIGN KEY fk_workout_user,
    ADD CONSTRAINT fk_workout_history_user FOREIGN KEY (user_id) REFERENCES social_user (id),
    DROP FOREIGN KEY fk_workout_routine,
    RENAME INDEX fk_workout_routine TO fk_workout_history_template,
    ADD CONSTRAINT fk_workout_history_template FOREIGN KEY (routine_id) REFERENCES routine (id) ON DELETE SET NULL,
    RENAME INDEX uk_workout_client TO uk_workout_history_client,
    RENAME INDEX idx_workout_started_at TO idx_workout_history_started_at, ALGORITHM=INPLACE;
ALTER TABLE workout_exercise
    DROP FOREIGN KEY fk_workout_exercise_workout,
    RENAME INDEX fk_workout_exercise_workout TO fk_workout_exercise_history_history,
    ADD CONSTRAINT fk_workout_exercise_history_history FOREIGN KEY (workout_id) REFERENCES workout (id),
    DROP FOREIGN KEY fk_workout_exercise_exercise,
    RENAME INDEX fk_workout_exercise_exercise TO fk_workout_exercise_history_exercise,
    ADD CONSTRAINT fk_workout_exercise_history_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id), ALGORITHM=INPLACE;
ALTER TABLE workout_set
    DROP FOREIGN KEY fk_workout_set_parent,
    RENAME INDEX fk_workout_set_parent TO fk_workout_exercise_set_history_parent,
    ADD CONSTRAINT fk_workout_exercise_set_history_parent FOREIGN KEY (workout_exercise_id) REFERENCES workout_exercise (id),
    RENAME INDEX idx_workout_set_record TO idx_workout_exercise_set_history_record, ALGORITHM=INPLACE;
ALTER TABLE routine
    DROP FOREIGN KEY fk_routine_user,
    ADD CONSTRAINT fk_workout_template_user FOREIGN KEY (user_id) REFERENCES social_user (id),
    RENAME INDEX uk_routine_client TO uk_workout_template_client, ALGORITHM=INPLACE;
ALTER TABLE routine_exercise
    DROP FOREIGN KEY fk_routine_exercise_routine,
    RENAME INDEX fk_routine_exercise_routine TO fk_workout_exercise_template_template,
    ADD CONSTRAINT fk_workout_exercise_template_template FOREIGN KEY (routine_id) REFERENCES routine (id),
    DROP FOREIGN KEY fk_routine_exercise_exercise,
    RENAME INDEX fk_routine_exercise_exercise TO fk_workout_exercise_template_exercise,
    ADD CONSTRAINT fk_workout_exercise_template_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id), ALGORITHM=INPLACE;
ALTER TABLE routine_set
    DROP FOREIGN KEY fk_routine_set_parent,
    RENAME INDEX fk_routine_set_parent TO fk_workout_exercise_set_template_parent,
    ADD CONSTRAINT fk_workout_exercise_set_template_parent FOREIGN KEY (routine_exercise_id) REFERENCES routine_exercise (id), ALGORITHM=INPLACE;
SET SESSION foreign_key_checks=1;
ALTER TABLE workout_set RENAME COLUMN workout_exercise_id TO workout_exercise_history_id, RENAME COLUMN duration_seconds TO duration, RENAME COLUMN rest_seconds TO rest, ALGORITHM=INPLACE;
ALTER TABLE workout_exercise RENAME COLUMN workout_id TO workout_history_id, ALGORITHM=INPLACE;
ALTER TABLE workout RENAME COLUMN routine_id TO workout_template_id, RENAME COLUMN active_duration_seconds TO active_duration, ALGORITHM=INPLACE;
ALTER TABLE routine_set RENAME COLUMN routine_exercise_id TO workout_exercise_template_id, RENAME COLUMN target_duration_seconds TO target_duration, ALGORITHM=INPLACE;
ALTER TABLE routine_exercise RENAME COLUMN routine_id TO workout_template_id, ALGORITHM=INPLACE;
RENAME TABLE routine_set TO workout_exercise_set_template,
    routine_exercise TO workout_exercise_template,
    routine TO workout_template,
    workout_set TO workout_exercise_set_history,
    workout_exercise TO workout_exercise_history,
    workout TO workout_history;
