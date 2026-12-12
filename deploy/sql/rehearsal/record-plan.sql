SET @u=UNHEX(LPAD('1',32,'0')), @e=UNHEX(LPAD('2',32,'0'));
EXPLAIN ANALYZE SELECT id FROM (
 SELECT s.id, ROW_NUMBER() OVER (PARTITION BY s.exercise_id ORDER BY s.record_value DESC,w.started_at,w.created_at,w.id,e.sort_order,s.sort_order,s.id) AS rn
 FROM workout_exercise_set_history s JOIN workout_exercise_history e ON s.workout_exercise_history_id=e.id JOIN workout_history w ON e.workout_history_id=w.id
 WHERE s.user_id=@u AND s.exercise_id=@e AND s.record_value IS NOT NULL AND w.deleted_at IS NULL
) ranked WHERE rn=1;
SET @u=UNHEX(LPAD('1',32,'0')), @e=UNHEX(LPAD('2',32,'0'));
EXPLAIN ANALYZE SELECT id FROM (
 SELECT s.id, ROW_NUMBER() OVER (PARTITION BY e.exercise_id ORDER BY s.record_value DESC,w.started_at,w.created_at,w.id,e.sort_order,s.sort_order,s.id) AS rn
 FROM workout_exercise_set_history s JOIN workout_exercise_history e ON s.workout_exercise_history_id=e.id JOIN workout_history w ON e.workout_history_id=w.id
 WHERE w.user_id=@u AND e.exercise_id=@e AND s.record_value IS NOT NULL AND w.deleted_at IS NULL
) ranked WHERE rn=1;
