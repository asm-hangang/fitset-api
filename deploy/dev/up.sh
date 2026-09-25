#!/bin/sh
# 비밀값은 파일에 남기지 않는다. SSM 에서 읽어 compose 프로세스 환경으로만 넘긴다.
set -e
cd /opt/fitset
REGION=ap-northeast-2
REGISTRY=729743892772.dkr.ecr.$REGION.amazonaws.com

# --output text 를 쓰지 않는다. JWT 개인키가 28줄짜리 PEM 인데 text 출력이
# 줄바꿈을 뭉개서, 깨진 키로 서명하는 상태가 조용히 만들어진다.
# JSON 을 파싱해 바이트 그대로 읽는다.
ssm() {
  aws ssm get-parameter --region "$REGION" --name "$1" --with-decryption --output json \
    | python3 -c 'import sys,json;sys.stdout.write(json.load(sys.stdin)["Parameter"]["Value"])'
}

DB_URL=$(ssm /fitset/dev/db/url)
DB_USERNAME=$(ssm /fitset/dev/db/username)
DB_PASSWORD=$(ssm /fitset/dev/db/password)
JWT_PRIVATE_KEY=$(ssm /fitset/dev/jwt/private-key)
JWT_KEY_ID=$(ssm /fitset/dev/jwt/key-id)
DD_API_KEY=$(ssm /fitset/dev/datadog/api-key)
DD_SITE=$(ssm /fitset/dev/datadog/site)
SLACK_ERROR_WEBHOOK_URL=$(ssm /fitset/dev/slack/error-webhook-url)
MEDIA_BASE_URL=$(ssm /fitset/dev/media/base-url)
FIREBASE_SERVICE_ACCOUNT=$(ssm /fitset/dev/firebase/service-account)
KAKAO_ADMIN_KEY=$(ssm /fitset/dev/kakao/admin-key)
export DB_URL DB_USERNAME DB_PASSWORD JWT_PRIVATE_KEY JWT_KEY_ID DD_API_KEY DD_SITE SLACK_ERROR_WEBHOOK_URL MEDIA_BASE_URL FIREBASE_SERVICE_ACCOUNT KAKAO_ADMIN_KEY
export APP_VERSION="$(cat /opt/fitset/image)"
export APP_IMAGE="$REGISTRY/fitset-api:$APP_VERSION"

# ECR 은 익명 풀을 허용하지 않는다. 로그인 없이 up 하면 이미지를 못 받는다.
aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "$REGISTRY"

docker compose up -d --remove-orphans
docker image prune -f
