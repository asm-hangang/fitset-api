-- Empty standalone MySQL 8.4 only. All IDs and measurements are synthetic.
SET SESSION cte_max_recursion_depth=50001;
CREATE TEMPORARY TABLE nums (n INT PRIMARY KEY);
INSERT INTO nums WITH RECURSIVE t(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM t WHERE n<50000) SELECT n FROM t;
INSERT INTO social_user(id,provider,provider_user_id,email) SELECT UNHEX(LPAD(HEX(n),32,'0')),'TEST',n,'test' FROM nums WHERE n<=100;
INSERT INTO equipment(id,thumbnail_key,name,description) VALUES (UUID_TO_BIN(UUID()),'test','test','test');
INSERT INTO exercise(id,name,thumbnail_key,video_key,difficulty,exercise_type,equipment_id,instructions)
SELECT UNHEX(LPAD(HEX(n),32,'0')),n,n,n,'BEGINNER','WEIGHT_AND_REPS',equipment.id,JSON_ARRAY() FROM nums CROSS JOIN equipment WHERE n<=50;
INSERT INTO workout_template(id,user_id,client_id,name,is_ai_generated)
SELECT UNHEX(LPAD(HEX(n),32,'0')),UNHEX(LPAD(HEX(1+(n-1)%100),32,'0')),UUID_TO_BIN(UUID()),n,0 FROM nums WHERE n<=5000;
INSERT INTO workout_exercise_template(id,workout_template_id,exercise_id,sort_order)
SELECT UUID_TO_BIN(UUID()),t.id,UNHEX(LPAD(HEX(n),32,'0')),n FROM workout_template t JOIN nums ON n<=5;
INSERT INTO workout_exercise_set_template(id,workout_exercise_template_id,sort_order)
SELECT UUID_TO_BIN(UUID()),e.id,n FROM workout_exercise_template e JOIN nums ON n<=4;
INSERT INTO workout_history(id,user_id,client_id,workout_template_id,started_at,ended_at,active_duration)
SELECT UNHEX(LPAD(HEX(n),32,'0')),UNHEX(LPAD(HEX(1+(n-1)%100),32,'0')),UUID_TO_BIN(UUID()),UNHEX(LPAD(HEX(1+(n-1)%5000),32,'0')),TIMESTAMPADD(MINUTE,n,'2026-01-01'),TIMESTAMPADD(MINUTE,n+1,'2026-01-01'),60 FROM nums;
INSERT INTO workout_heart_rate(id,workout_id,user_id,average_bpm,max_bpm,bars,zone_seconds)
SELECT UUID_TO_BIN(UUID()),id,user_id,100,140,JSON_ARRAY(),JSON_ARRAY() FROM workout_history LIMIT 24;
INSERT INTO workout_exercise_history(id,workout_history_id,exercise_id,sort_order)
SELECT UUID_TO_BIN(UUID()),w.id,UNHEX(LPAD(HEX(1+(TIMESTAMPDIFF(MINUTE,'2026-01-01',w.started_at) DIV 100 + n)%50),32,'0')),n FROM workout_history w JOIN nums ON n<=5;
INSERT INTO workout_exercise_set_history(id,workout_exercise_history_id,user_id,exercise_id,sort_order,weight,reps,rest,record_value)
SELECT UUID_TO_BIN(UUID()),e.id,w.user_id,e.exercise_id,n,60,10,90,80 FROM workout_exercise_history e JOIN workout_history w ON w.id=e.workout_history_id JOIN nums ON n<=4;
ANALYZE TABLE workout_history,workout_exercise_history,workout_exercise_set_history;
