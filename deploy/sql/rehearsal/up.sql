-- Dedicated MySQL session with writers stopped. DDL commits per statement. Stop on error.
SET SESSION lock_wait_timeout=5;
RENAME TABLE workout_exercise_set_template TO routine_set,
    workout_exercise_template TO routine_exercise,
    workout_template TO routine,
    workout_exercise_set_history TO workout_set,
    workout_exercise_history TO workout_exercise,
    workout_history TO workout;
ALTER TABLE routine_exercise RENAME COLUMN workout_template_id TO routine_id, ALGORITHM=INPLACE;
ALTER TABLE routine_set RENAME COLUMN workout_exercise_template_id TO routine_exercise_id, RENAME COLUMN target_duration TO target_duration_seconds, ALGORITHM=INPLACE;
ALTER TABLE workout RENAME COLUMN workout_template_id TO routine_id, RENAME COLUMN active_duration TO active_duration_seconds, ALGORITHM=INPLACE;
ALTER TABLE workout_exercise RENAME COLUMN workout_history_id TO workout_id, ALGORITHM=INPLACE;
ALTER TABLE workout_set RENAME COLUMN workout_exercise_history_id TO workout_exercise_id, RENAME COLUMN duration TO duration_seconds, RENAME COLUMN rest TO rest_seconds, ALGORITHM=INPLACE;
SET SESSION foreign_key_checks=0;
ALTER TABLE routine_set
    DROP FOREIGN KEY fk_workout_exercise_set_template_parent,
    RENAME INDEX fk_workout_exercise_set_template_parent TO fk_routine_set_parent,
    ADD CONSTRAINT fk_routine_set_parent FOREIGN KEY (routine_exercise_id) REFERENCES routine_exercise (id), ALGORITHM=INPLACE;
ALTER TABLE routine_exercise
    DROP FOREIGN KEY fk_workout_exercise_template_template,
    RENAME INDEX fk_workout_exercise_template_template TO fk_routine_exercise_routine,
    ADD CONSTRAINT fk_routine_exercise_routine FOREIGN KEY (routine_id) REFERENCES routine (id),
    DROP FOREIGN KEY fk_workout_exercise_template_exercise,
    RENAME INDEX fk_workout_exercise_template_exercise TO fk_routine_exercise_exercise,
    ADD CONSTRAINT fk_routine_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id), ALGORITHM=INPLACE;
ALTER TABLE routine
    DROP FOREIGN KEY fk_workout_template_user,
    ADD CONSTRAINT fk_routine_user FOREIGN KEY (user_id) REFERENCES social_user (id),
    RENAME INDEX uk_workout_template_client TO uk_routine_client, ALGORITHM=INPLACE;
ALTER TABLE workout_set
    DROP FOREIGN KEY fk_workout_exercise_set_history_parent,
    RENAME INDEX fk_workout_exercise_set_history_parent TO fk_workout_set_parent,
    ADD CONSTRAINT fk_workout_set_parent FOREIGN KEY (workout_exercise_id) REFERENCES workout_exercise (id),
    RENAME INDEX idx_workout_exercise_set_history_record TO idx_workout_set_record, ALGORITHM=INPLACE;
ALTER TABLE workout_exercise
    DROP FOREIGN KEY fk_workout_exercise_history_history,
    RENAME INDEX fk_workout_exercise_history_history TO fk_workout_exercise_workout,
    ADD CONSTRAINT fk_workout_exercise_workout FOREIGN KEY (workout_id) REFERENCES workout (id),
    DROP FOREIGN KEY fk_workout_exercise_history_exercise,
    RENAME INDEX fk_workout_exercise_history_exercise TO fk_workout_exercise_exercise,
    ADD CONSTRAINT fk_workout_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id), ALGORITHM=INPLACE;
ALTER TABLE workout
    DROP FOREIGN KEY fk_workout_history_user,
    ADD CONSTRAINT fk_workout_user FOREIGN KEY (user_id) REFERENCES social_user (id),
    DROP FOREIGN KEY fk_workout_history_template,
    RENAME INDEX fk_workout_history_template TO fk_workout_routine,
    ADD CONSTRAINT fk_workout_routine FOREIGN KEY (routine_id) REFERENCES routine (id) ON DELETE SET NULL,
    RENAME INDEX uk_workout_history_client TO uk_workout_client,
    RENAME INDEX idx_workout_history_started_at TO idx_workout_started_at, ALGORITHM=INPLACE;
SET SESSION foreign_key_checks=1;
CREATE TABLE rehearsal_hr_ids AS SELECT workout_id,id FROM workout_heart_rate;
ALTER TABLE workout_heart_rate DROP PRIMARY KEY, ADD PRIMARY KEY (workout_id), DROP INDEX uk_workout_heart_rate_workout, DROP COLUMN id;

-- fitset-ai가 새 테이블로 전환될 때까지 기존 조회 계약을 유지한다.
CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER VIEW workout_history AS
SELECT id, user_id, started_at, ended_at, active_duration_seconds AS active_duration, deleted_at
FROM workout;

CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER VIEW workout_exercise_history AS
SELECT id, workout_id AS workout_history_id, exercise_id, sort_order
FROM workout_exercise;

CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER VIEW workout_exercise_set_history AS
SELECT id, workout_exercise_id AS workout_exercise_history_id, sort_order,
       duration_seconds AS duration, rest_seconds AS rest, weight, reps
FROM workout_set;
