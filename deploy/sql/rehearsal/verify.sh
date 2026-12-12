#!/usr/bin/env bash
# Local rehearsal only. The container has no network, host ports or persistent volumes.
set -euo pipefail
cd "$(dirname "$0")"
base=5cb462a79b8f57ef5a5cb7f5bfeba0796b908462
tmp=$(mktemp -d)
id=$(docker run --rm -d --network none -e MYSQL_ALLOW_EMPTY_PASSWORD=yes -e MYSQL_DATABASE=rehearsal mysql:8.4)
cleanup() {
    docker stop "$id" >/dev/null || true
    rm -f "$tmp"/{before,after,expected,actual,current}
    rmdir "$tmp"
}
trap cleanup EXIT
sql() { docker exec -i "$id" mysql -Nr rehearsal "$@"; }
for i in {1..90}; do
    if docker exec "$id" mysqladmin -h127.0.0.1 ping --silent 2>/dev/null; then break; fi
    sleep 1
done
# Existing dev lacks the three supplementary indexes in the base snapshot.
git show "$base:src/main/resources/db/schema.sql" | sed '/KEY idx_workout_user_/d;/KEY idx_routine_user_updated/d' | sql
sql <sample.sql
sql <record-plan.sql
time sql <../708-indexes.sql
old=workout_template,workout_exercise_template,workout_exercise_set_template,workout_history,workout_exercise_history,workout_exercise_set_history,workout_heart_rate
new=routine,routine_exercise,routine_set,workout,workout_exercise,workout_set
sql -e "CHECKSUM TABLE $old" | cut -f2 >"$tmp/before"
time sql <up.sql
sql -e "CHECKSUM TABLE $new" | cut -f2 >"$tmp/current"
head -6 "$tmp/before" | diff -u - "$tmp/current"
test "$(sql -e 'SELECT COUNT(*) FROM workout_set')" = 1000000
test "$(sql -e 'SELECT COUNT(*) FROM workout_heart_rate JOIN rehearsal_hr_ids USING(workout_id)')" = 24
sql -e 'CREATE DATABASE candidate'
docker exec -i "$id" mysql candidate <../../../src/main/resources/db/schema.sql
test "$(sql -e 'SELECT COUNT(*) FROM workout_history w JOIN workout_exercise_history e ON e.workout_history_id=w.id JOIN workout_exercise_set_history s ON s.workout_exercise_history_id=e.id WHERE w.active_duration=60 AND s.rest=90 AND s.duration IS NULL')" = 1000000
metadata() {
    sql -e "SELECT table_name,ordinal_position,column_name,column_type,is_nullable,column_default,extra FROM information_schema.columns WHERE table_schema='$1' AND table_name!='rehearsal_hr_ids' ORDER BY 1,2;
    SELECT table_name,index_name,seq_in_index,column_name,non_unique FROM information_schema.statistics WHERE table_schema='$1' ORDER BY 1,2,3;
    SELECT table_name,constraint_name,column_name,referenced_table_name,referenced_column_name FROM information_schema.key_column_usage WHERE table_schema='$1' ORDER BY 1,2,3;
    SELECT table_name,constraint_name,update_rule,delete_rule FROM information_schema.referential_constraints WHERE constraint_schema='$1' ORDER BY 1,2;"
}
metadata candidate >"$tmp/expected"
metadata rehearsal >"$tmp/actual"
diff -u "$tmp/expected" "$tmp/actual"
time sql <down.sql
sql -e "CHECKSUM TABLE $old" | cut -f2 >"$tmp/after"
diff -u "$tmp/before" "$tmp/after"
echo 'Migration, metadata and rollback checks passed.'
