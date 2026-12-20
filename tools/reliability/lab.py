"""Run from the repository root with Python 3.10+ and a local Docker engine."""

import argparse
import concurrent.futures
import contextlib
import json
import os
import secrets
import subprocess as sp
import tempfile
import threading
import time
import urllib.error
import urllib.request
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

OUT = Path("build/reliability")
DB = Path("src/main/resources/db")
NET = "fitset-lab-" + secrets.token_hex(5)
PASSWORD = secrets.token_hex(16)
USERS = [str(uuid.uuid4()) for _ in range(4)]
HTTP = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def run(*cmd, data=None, **kw):
    return sp.check_output(cmd, input=data, text=True, **kw).strip()


def wait_for(check, label, timeout=60):
    limit = time.monotonic() + timeout
    while time.monotonic() < limit:
        try:
            if check():
                return
        except (OSError, sp.CalledProcessError):
            pass
        time.sleep(0.4)
    raise RuntimeError("Timeout: " + label)


def container(stack, name, image, ports, options=(), args=()):
    bindings = [arg for port in ports for arg in ("-p", f"127.0.0.1::{port}")]
    cid = run(
        "docker", "run", "-d", "--network", NET, "--network-alias", name, *bindings, *options, image, *args
    )
    stack.callback(run, "docker", "rm", "-fv", cid)
    return [cid] + [run("docker", "port", cid, str(p)).split(":")[-1] for p in ports]


def request(url, path, method="GET", body=None, token=None, timeout=22):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(url + path, data=data, headers=headers, method=method)
    try:
        with HTTP.open(req, timeout=timeout) as res:
            return res.status, json.loads(res.read() or b"{}")
    except urllib.error.HTTPError as exc:
        return exc.code, exc.read().decode()[:250]


def sql(query, database="fitset", **kw):
    return run(
        "docker",
        "exec",
        "-i",
        "-e",
        "MYSQL_PWD=" + PASSWORD,
        mysql,
        "mysql",
        "-uroot",
        "-NBr",
        database,
        data=query,
        **kw,
    )


def dump(database, *flags):
    return run(
        "docker",
        "exec",
        "-e",
        "MYSQL_PWD=" + PASSWORD,
        mysql,
        "mysqldump",
        "-uroot",
        "--skip-comments",
        "--single-transaction",
        "--set-gtid-purged=OFF",
        "--order-by-primary",
        "--hex-blob",
        *flags,
        database,
    )


def jdbc(port, db="fitset"):
    return f"jdbc:mysql://127.0.0.1:{port}/{db}?sslMode=DISABLED&allowPublicKeyRetrieval=true&connectionTimeZone=UTC"


def migration_test(port):
    def migrate(action, db):
        env["SPRING_DATASOURCE_URL"] = jdbc(port, db)
        with (OUT / "migration.log").open("a") as log:
            sp.run([*java, "Lab", action], env=env, stdout=log, stderr=log, check=True)

    sql("CREATE DATABASE snapshot; CREATE DATABASE upgraded; CREATE DATABASE restored;")
    sql((DB / "schema.sql").read_text(), "snapshot")
    sql((DB / "migration/V1__baseline.sql").read_text(), "upgraded")
    migrate("baseline", "upgraded")
    for db in ("upgraded", "fitset"):
        migrate("migrate", db)
        migrate("validate", db)
        schema = dump(db, "--no-data", f"--ignore-table={db}.flyway_schema_history")
        assert schema.replace(
            "DEFINER=`root`@`%` SQL SECURITY INVOKER", "DEFINER=`root`@`localhost` SQL SECURITY INVOKER"
        ) == dump("snapshot", "--no-data"), f"schema drift in {db}"
    sql((DB / "seed.sql").read_text())
    for i, uid in enumerate(USERS):
        sql(f"""INSERT INTO social_user (id, provider, provider_user_id, email)
            VALUES (UUID_TO_BIN('{uid}'),'GOOGLE','lab{i}','lab{i}@example.invalid');
            INSERT INTO user_profile (id,user_id,nickname,profile_image_url,gender,birth_date,
                height,workout_goal,level) VALUES (UUID_TO_BIN(UUID()),UUID_TO_BIN('{uid}'),
                'lab{i}','','MALE','1995-01-01',175,'STRENGTH','BEGINNER');""")
    print(
        "Flyway fresh + baseline + validate + snapshot OK", sql("SELECT COUNT(*) FROM exercise"), "exercises"
    )


def restore_test():
    backup = dump("fitset")
    sql(backup, "restored")

    def canonical(ddl):
        return ddl.replace(" CHARACTER SET utf8mb4 COLLATE utf8mb4_", " COLLATE utf8mb4_")

    assert canonical(dump("fitset", "--no-data")) == canonical(dump("restored", "--no-data")), "DDL differs"
    assert dump("fitset", "--no-create-info") == dump("restored", "--no-create-info"), "data differs"
    print("Restore OK", len(backup.encode()), "bytes", len(sql("SHOW TABLES").splitlines()), "tables")


def proxy(name, enabled):
    status, _ = request(control, "/proxies/" + name, "POST", {"enabled": enabled})
    assert status == 200, status


class IdentityStub(BaseHTTPRequestHandler):
    def do_GET(self):
        user = self.headers["Authorization"].split(" ")[1]
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps({"id": user}).encode())

    def log_message(self, fmt, *args):
        pass


def login_test():
    def login(i):
        return lambda: request(
            url, "/api/v1/auth/login", "POST", {"provider": "KAKAO", "providerToken": "local" + str(i)}
        )

    for i in range(10):
        sql(
            f"INSERT INTO social_user (id, provider, provider_user_id, email) VALUES (uuid_to_bin(uuid()),'KAKAO','local{i}','mock{i}@example.invalid')"
        )
    results = concurrent_calls(*(login(i) for i in range(10)))
    assert all(code == 200 and response.get("accessToken") for code, response in results), [
        r[0] for r in results
    ]
    assert len({r["user"]["id"] for _, r in results}) == 10
    print("Concurrent login with local OAuth stub OK")


def setup_network(stack):
    stub = stack.enter_context(ThreadingHTTPServer(("127.0.0.1", 0), IdentityStub))
    threading.Thread(target=stub.serve_forever, daemon=True).start()
    stack.callback(stub.shutdown)
    env["SPRING_APPLICATION_JSON"] = json.dumps(
        {"fitset.oauth.kakao.user-info-uri": f"http://127.0.0.1:{stub.server_port}/me"}
    )
    global control, redis, sqs, queue, dead
    (redis,) = container(stack, "cache", "redis:7.4-alpine", [])
    _, api, database, cache = container(
        stack, "proxy", "ghcr.io/shopify/toxiproxy:2.12.0", [8474, 13306, 16379]
    )
    control = "http://127.0.0.1:" + api
    wait_for(lambda: request(control, "/proxies")[0] == 200, "toxiproxy")
    for name, port, upstream in [("redis", 16379, "cache:6379"), ("mysql", 13306, "db:3306")]:
        status, _ = request(
            control, "/proxies", "POST", {"name": name, "listen": f"0.0.0.0:{port}", "upstream": upstream}
        )
        assert status == 201, status
    env.update(SPRING_DATASOURCE_URL=jdbc(database), REDIS_HOST="127.0.0.1", REDIS_PORT=cache)
    sqs, port = container(
        stack,
        "queue",
        "localstack/localstack:4.10.0",
        [4566],
        ["-e", "SERVICES=sqs", "-e", "SQS_ENDPOINT_STRATEGY=dynamic", "-e", "DISABLE_EVENTS=1"],
    )
    endpoint = "http://127.0.0.1:" + port
    wait_for(lambda: request(endpoint, "/_localstack/health")[0] == 200, "sqs")
    dead = endpoint + "/000000000000/feed-dlq"
    queue = endpoint + "/000000000000/feed"
    aws("create-queue", "--queue-name", "feed-dlq")
    policy = json.dumps(
        {"deadLetterTargetArn": "arn:aws:sqs:ap-northeast-2:000000000000:feed-dlq", "maxReceiveCount": "2"}
    )
    aws(
        "create-queue",
        "--queue-name",
        "feed",
        "--attributes",
        json.dumps({"VisibilityTimeout": "3", "RedrivePolicy": policy}),
    )
    env.update(
        SPRING_CLOUD_AWS_SQS_ENDPOINT=endpoint,
        AWS_ACCESS_KEY_ID="test",
        AWS_SECRET_ACCESS_KEY="test",
        FEED_FAN_OUT_QUEUE_URL=queue,
        FEED_FAN_OUT_DLQ_URL=dead,
    )


def aws(*args):
    return run("docker", "exec", "-e", "AWS_DEFAULT_REGION=ap-northeast-2", sqs, "awslocal", "sqs", *args)


def start_api(stack):
    global url, tokens
    ready = Path(stack.enter_context(tempfile.TemporaryDirectory())) / "ready"
    log = stack.enter_context((OUT / "api.log").open("w"))
    proc = sp.Popen(
        [*java, "-Xmx512m", "-XX:ActiveProcessorCount=2", "Lab", "serve", str(ready), *USERS],
        env=env,
        stdout=log,
        stderr=log,
    )

    def stop():
        proc.terminate()
        try:
            proc.wait(timeout=30)
        except sp.TimeoutExpired:
            proc.kill()
            proc.wait()

    stack.callback(stop)
    wait_for(lambda: proc.poll() is not None or (ready.exists() and ready.stat().st_size), "API")
    if proc.poll() is not None:
        raise RuntimeError("API failed, see build/reliability/api.log")
    port, *tokens = ready.read_text().splitlines()
    url = "http://127.0.0.1:" + port
    print("API ready")
    return proc


def api(path, method="GET", body=None, user=0):
    return request(url, "/api/v1/" + path, method, body, tokens[user])


def concurrent_calls(*calls):
    gate = threading.Barrier(len(calls), timeout=8)

    def invoke(call):
        gate.wait()
        return call()

    with concurrent.futures.ThreadPoolExecutor(max_workers=len(calls)) as pool:
        return list(pool.map(invoke, calls))


def burst(path, status, body=None, user=0):
    replies = concurrent_calls(*([lambda: api(path, "POST", body, user)] * 10))
    codes = [r[0] for r in replies]
    print(path.split("/")[0], "concurrent", codes)
    assert codes == [status] * len(codes), next(r for r in replies if r[0] != status)
    return [r[1] for r in replies]


def race_test(body):
    status, created = api("workouts", "POST", dict(body, clientId=str(uuid.uuid4())), 2)
    assert status == 201, created
    path = "workouts/" + created["id"]
    update = {k: v for k, v in body.items() if k not in ("feed", "clientId")}
    update["activeDuration"] = 300
    updated, deleted = concurrent_calls(
        lambda: api(path, "PUT", update, 2), lambda: api(path, "DELETE", None, 2)
    )
    print("edit/delete", updated[0], deleted[0])
    assert updated[0] in (204, 404) and deleted[0] == 204
    assert api(path, user=2)[0] == 404
    assert sql(f"SELECT count(*) FROM feed WHERE workout_id=uuid_to_bin('{created['id']}')") == "0"
    saved, removed = concurrent_calls(
        lambda: api("workouts", "POST", body, 3), lambda: api("users/me", "DELETE", None, 3)
    )
    print("save/withdraw", saved[0], removed[0])
    assert removed[0] == 204 and saved[0] in (201, 401, 404), (saved[0], removed[0])
    for table, key in [
        ("social_user", "id"),
        ("user_profile", "user_id"),
        ("workout", "user_id"),
        ("feed", "user_id"),
    ]:
        assert sql(f"SELECT count(*) FROM {table} WHERE {key}=uuid_to_bin('{USERS[3]}')") == "0"


def chaos_test(feed_id):
    key = "timeline:{" + USERS[1] + "}"

    def timeline():
        return run("docker", "exec", redis, "redis-cli", "zrange", key, "0", "-1").splitlines()

    wait_for(lambda: timeline().count(feed_id) == 1, "SQS to follower Redis timeline", 25)
    assert api("feeds", user=1)[0] == 200
    for _ in range(2):
        aws("send-message", "--queue-url", queue, "--message-body", feed_id)
    aws("send-message", "--queue-url", queue, "--message-body", "intentional-invalid-lab-message")
    wait_for(
        lambda: (
            "intentional-invalid-lab-message"
            in aws("receive-message", "--queue-url", dead, "--wait-time-seconds", "1")
        ),
        "dead letter",
        40,
    )
    assert timeline().count(feed_id) == 1
    print("SQS fan-out, duplicate delivery and DLQ OK")
    sql(
        f"INSERT INTO feed_fan_out_outbox (id,feed_id,created_at) VALUES (uuid_to_bin(uuid()),uuid_to_bin('{feed_id}'),now()-interval 2 minute)"
    )
    assert request(url, "/internal/v1/feed-fan-out-relays", "POST")[0] == 204
    assert sql("SELECT count(*) FROM feed_fan_out_outbox") == "0"
    print("Stale outbox relayed OK")
    proxy("redis", False)
    try:
        started = time.monotonic()
        status, feed = api("feeds", user=1)
        print("Redis disconnected, feed latency ms", round(1000 * (time.monotonic() - started)))
        assert status == 200 and feed["items"], (status, str(feed)[:150])
        first = feed["items"][0]
        assert first["likeCount"] == first["commentCount"] == 1
    finally:
        proxy("redis", True)
    wait_for(lambda: request(url, "/actuator/health")[0] == 200, "Redis reconnect")
    print("Redis outage fallback and recovery OK")
    proxy("mysql", False)
    try:
        status, _ = api("workouts")
        assert 500 <= status < 600, status
    finally:
        proxy("mysql", True)
    wait_for(lambda: api("workouts")[0] == 200, "MySQL reconnect")
    print("MySQL outage and recovery OK", status, "-> 200")


def load_test(proc, body):
    extra = {
        "PATH": os.environ["PATH"],
        "HOME": os.environ["HOME"],
        "LAB_URL": url,
        "LAB_TOKEN": tokens[0],
        "LAB_RPS": os.getenv("LAB_RPS", "30"),
        "LAB_DURATION": os.getenv("LAB_DURATION", "30s"),
        "LAB_BODY": json.dumps(body),
        "K6_NO_USAGE_REPORT": "true",
        "NO_PROXY": "127.0.0.1",
    }
    jfr = (OUT / "load.jfr").absolute()
    profiler = os.getenv("ASPROF")
    recording = (OUT / "async.jfr").absolute()
    with contextlib.ExitStack() as stack:
        run("jcmd", str(proc.pid), "JFR.start", "name=load", "settings=profile", "filename=" + str(jfr))
        stack.callback(run, "jcmd", str(proc.pid), "JFR.stop", "name=load")
        if profiler:
            run(profiler, "start", "-e", "cpu,alloc,lock", "-f", str(recording), str(proc.pid))
            stack.callback(run, profiler, "stop", str(proc.pid))
        with (OUT / "k6.log").open("w") as log:
            load = sp.Popen(
                ["k6", "run", "-q", "--summary-export", str(OUT / "k6.json"), "tools/reliability/load.js"],
                env=extra,
                stdout=log,
                stderr=log,
            )
            try:
                time.sleep(4)
                assert request(url, "/internal/v1/ranking-boards", "PUT")[0] == 204
                code = load.wait(timeout=300)
            finally:
                if load.poll() is None:
                    load.terminate()
                    load.wait()
    if profiler:
        converter = Path(profiler).with_name("jfrconv")
        for event in ("cpu", "alloc", "lock"):
            run(converter, "--" + event, recording, OUT / (event + ".html"))
    print((OUT / "k6.log").read_text()[-1500:])
    assert code == 0, code


def exercise_tests(proc):
    exercise = sql("SELECT BIN_TO_UUID(id) FROM exercise LIMIT 1")
    now = time.time()
    body = {
        "clientId": str(uuid.uuid4()),
        "startedAt": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(now - 3600)),
        "endedAt": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(now)),
        "activeDuration": 3500,
        "exercises": [
            {"exerciseId": exercise, "sets": [{"weight": 62.5, "reps": 10, "duration": 45, "rest": 90}]}
        ],
        "feed": {"visibility": "PUBLIC", "content": "lab"},
    }
    routine = {
        "clientId": str(uuid.uuid4()),
        "name": "lab",
        "exercises": [{"exerciseId": exercise, "sets": [{"targetReps": 10}]}],
    }
    login_test()
    assert api("feeds", user=1)[0] == 200
    burst("users/" + USERS[0] + "/followers", 204, user=1)
    assert sql("SELECT count(*) FROM follow") == "1"
    assert sql(f"SELECT follower_count FROM user_profile WHERE user_id=uuid_to_bin('{USERS[0]}')") == "1"
    assert len({r["routineId"] for r in burst("routines", 201, routine)}) == 1
    replies = burst("workouts", 201, body)
    assert len({r["id"] for r in replies}) == 1
    assert sql("SELECT (SELECT count(*) FROM workout),(SELECT count(*) FROM feed)") == "1\t1"
    feed_id = replies[0]["feed"]["id"]
    burst("feeds/" + feed_id + "/likes", 204, user=1)
    assert sql("SELECT count(*) FROM feed_like") == "1"
    assert api("feeds/" + feed_id + "/comments", "POST", {"content": "lab"}, 1)[0] == 201
    assert len(api("feeds/" + feed_id + "/comments", user=1)[1]["items"]) == 1
    assert sql("SELECT count(*) FROM routine") == "1"
    chaos_test(feed_id)
    race_test(body)
    if args.load:
        load_test(proc, body)
    plans = [
        f"SELECT id FROM workout WHERE user_id=uuid_to_bin('{USERS[0]}') AND client_id=uuid_to_bin('{body['clientId']}')",
        f"SELECT id FROM workout WHERE user_id=uuid_to_bin('{USERS[0]}') AND deleted_at IS NULL ORDER BY started_at DESC,id DESC LIMIT 21",
        "SELECT * FROM feed_fan_out_outbox WHERE created_at < now() - INTERVAL 10 SECOND ORDER BY created_at LIMIT 1000",
    ]
    (OUT / "plans.txt").write_text("\n".join(sql("EXPLAIN ANALYZE " + q) for q in plans))
    wait_for(lambda: sql("SELECT count(*) FROM feed_fan_out_outbox") == "0", "outbox drain")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--database-only", action="store_true")
    parser.add_argument("--load", action="store_true")
    args = parser.parse_args()
    if not __debug__:
        raise RuntimeError("Assertions must be enabled")
    java = ["java", "-cp", (OUT / "classpath").read_text()]
    env = {
        "PATH": os.environ["PATH"],
        "HOME": os.environ["HOME"],
        "AWS_EC2_METADATA_DISABLED": "true",
        "SPRING_CONFIG_LOCATION": "classpath:/application.yaml",
        "SPRING_DATASOURCE_USERNAME": "root",
        "SPRING_DATASOURCE_PASSWORD": PASSWORD,
        "SPRING_PROFILES_ACTIVE": "lab",
        "MEDIA_BASE_URL": "https://example.invalid",
        "ML_MODEL_ENV": "dev",
        "SERVER_ADDRESS": "127.0.0.1",
        "SERVER_PORT": "0",
        "SPRING_JPA_HIBERNATE_DDL_AUTO": "validate",
        "SPRING_DATASOURCE_HIKARI_CONNECTION_TIMEOUT": "2500",
    }
    with contextlib.ExitStack() as stack:
        run("docker", "network", "create", NET)
        stack.callback(run, "docker", "network", "rm", NET)
        mysql, db_port = container(
            stack,
            "db",
            "mysql:8.4.10",
            [3306],
            [
                "--tmpfs",
                "/var/lib/mysql",
                "-e",
                "MYSQL_DATABASE=fitset",
                "-e",
                "MYSQL_ROOT_PASSWORD=" + PASSWORD,
            ],
        )
        wait_for(
            lambda: (
                sql("SELECT 1", stderr=sp.DEVNULL) == "1"
                and run(
                    "docker",
                    "exec",
                    "-e",
                    "MYSQL_PWD=" + PASSWORD,
                    mysql,
                    "mysqladmin",
                    "ping",
                    "-h127.0.0.1",
                    stderr=sp.DEVNULL,
                ).startswith("mysqld")
            ),
            "mysql",
        )
        migration_test(db_port)
        if not args.database_only:
            setup_network(stack)
            exercise_tests(start_api(stack))
        restore_test()
