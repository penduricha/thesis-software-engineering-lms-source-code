#!/usr/bin/env bash
# =============================================================================
# Script quản trị cụm Docker cho Hệ thống Luyện thi & Thi đấu C/C++ chuẩn ICPC
# Tương thích: Linux / Ubuntu 22.04, 24.04, 26.04 LTS (Docker Compose v2 & v1)
#
# Cụm dịch vụ (4 containers thuộc 3 tầng):
#   1. icpc-mariadb      : MariaDB 11.4 LTS (Schema + Seed tự động)
#   2. icpc-backend      : Spring Boot 3.4 (Java 21) + gcc/g++ C11/C++17 Judge
#   3. icpc-web-lecturer : Vue 3 Cổng Giảng Viên (Nginx SPA + Proxy /api)
#   4. icpc-web-student  : Vue 3 Cổng Sinh Viên (Nginx SPA + Proxy /api)
#
# Cách sử dụng:
#   chmod +x build-containers.sh
#   ./build-containers.sh up        # Build và chạy toàn bộ cụm container
#   ./build-containers.sh ps        # Xem trạng thái các container
#   ./build-containers.sh logs      # Xem log trực tiếp của Spring Boot (hoặc truyền tên service)
#   ./build-containers.sh down      # Dừng toàn bộ container, giữ nguyên dữ liệu DB
#   ./build-containers.sh clean     # Dừng và xóa sạch container + dữ liệu volume DB + ảnh cục bộ
# =============================================================================

set -Eeuo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_ROOT"

COMPOSE_FILE="$PROJECT_ROOT/docker-compose.yml"
ENV_FILE="$PROJECT_ROOT/.env"
ENV_EXAMPLE="$PROJECT_ROOT/.env.example"

# Màu sắc hiển thị trên terminal Linux
if [[ -t 1 ]]; then
  C_RESET='\033[0m'
  C_BOLD='\033[1m'
  C_BLUE='\033[1;34m'
  C_GREEN='\033[1;32m'
  C_YELLOW='\033[1;33m'
  C_RED='\033[1;31m'
else
  C_RESET=''
  C_BOLD=''
  C_BLUE=''
  C_GREEN=''
  C_YELLOW=''
  C_RED=''
fi

info()  { printf "${C_BLUE}[INFO]${C_RESET} %s\n" "$*"; }
ok()    { printf "${C_GREEN}[OK]${C_RESET} %s\n" "$*"; }
warn()  { printf "${C_YELLOW}[WARN]${C_RESET} %s\n" "$*"; }
err()   { printf "${C_RED}[ERROR]${C_RESET} %s\n" "$*" >&2; }

# Phát hiện lệnh Docker & Docker Compose trên Ubuntu 26.04 LTS
DOCKER_BIN=()
COMPOSE_CMD=()

detect_docker() {
  if ! command -v docker >/dev/null 2>&1; then
    err "Chưa tìm thấy lệnh 'docker' trên máy Ubuntu."
    err "Cài đặt nhanh trên Ubuntu 26.04:"
    err "  sudo apt update && sudo apt install -y docker.io docker-compose-v2"
    err "  sudo systemctl enable --now docker && sudo usermod -aG docker \$USER"
    exit 1
  fi

  if docker info >/dev/null 2>&1; then
    DOCKER_BIN=(docker)
  elif command -v sudo >/dev/null 2>&1 && sudo -n docker info >/dev/null 2>&1; then
    warn "User hiện tại chưa thuộc nhóm 'docker', tự động dùng 'sudo docker'."
    DOCKER_BIN=(sudo docker)
  else
    warn "Không thể kết nối Docker daemon bằng quyền user thường; đang thử gọi qua 'sudo'..."
    if command -v sudo >/dev/null 2>&1 && sudo docker info >/dev/null 2>&1; then
      DOCKER_BIN=(sudo docker)
    else
      err "Docker daemon chưa chạy hoặc bạn chưa có quyền truy cập /var/run/docker.sock."
      err "Hãy kiểm tra: sudo systemctl start docker && sudo usermod -aG docker \$USER"
      exit 1
    fi
  fi

  if "${DOCKER_BIN[@]}" compose version >/dev/null 2>&1; then
    COMPOSE_CMD=("${DOCKER_BIN[@]}" compose -f "$COMPOSE_FILE")
  elif command -v docker-compose >/dev/null 2>&1; then
    if [[ "${DOCKER_BIN[0]}" == "sudo" ]]; then
      COMPOSE_CMD=(sudo docker-compose -f "$COMPOSE_FILE")
    else
      COMPOSE_CMD=(docker-compose -f "$COMPOSE_FILE")
    fi
  else
    err "Chưa cài đặt plugin 'docker compose' (v2) hoặc 'docker-compose'."
    err "Trên Ubuntu 26.04 chạy: sudo apt install -y docker-compose-v2"
    exit 1
  fi
}

ensure_env_file() {
  if [[ ! -f "$ENV_FILE" ]]; then
    if [[ -f "$ENV_EXAMPLE" ]]; then
      cp "$ENV_EXAMPLE" "$ENV_FILE"
      info "Đã tự động khởi tạo tệp cấu hình '.env' từ '.env.example' (Cổng mặc định: 13306, 18080, 15173, 15174)."
    fi
  else
    # Tự động chuyển đổi nếu tệp .env cũ đang giữ các cổng dễ xung đột (3306, 8080, 5173, 5174)
    local migrated=0
    if grep -qE '^DB_PORT=3306$' "$ENV_FILE"; then
      sed -i 's/^DB_PORT=3306$/DB_PORT=13306/' "$ENV_FILE"
      migrated=1
    fi
    if grep -qE '^BACKEND_PORT=8080$' "$ENV_FILE"; then
      sed -i 's/^BACKEND_PORT=8080$/BACKEND_PORT=18080/' "$ENV_FILE"
      migrated=1
    fi
    if grep -qE '^LECTURER_PORT=5173$' "$ENV_FILE"; then
      sed -i 's/^LECTURER_PORT=5173$/LECTURER_PORT=15173/' "$ENV_FILE"
      migrated=1
    fi
    if grep -qE '^STUDENT_PORT=5174$' "$ENV_FILE"; then
      sed -i 's/^STUDENT_PORT=5174$/STUDENT_PORT=15174/' "$ENV_FILE"
      migrated=1
    fi
    if [[ "$migrated" -eq 1 ]]; then
      warn "Đã tự động cập nhật '.env' sang dải cổng mới (13306, 18080, 15173, 15174) để tránh đụng độ cổng 3306/8080/5173."
    fi
  fi
}

read_env_var() {
  local key="$1"
  local fallback="$2"
  if [[ -f "$ENV_FILE" ]]; then
    local val
    val="$(grep -E "^${key}=" "$ENV_FILE" | tail -n 1 | cut -d'=' -f2- | tr -d '\r' || true)"
    if [[ -n "$val" ]]; then
      printf "%s" "$val"
      return
    fi
  fi
  printf "%s" "$fallback"
}

print_endpoints() {
  local lecturer_port student_port backend_port db_port
  lecturer_port="$(read_env_var LECTURER_PORT 15173)"
  student_port="$(read_env_var STUDENT_PORT 15174)"
  backend_port="$(read_env_var BACKEND_PORT 18080)"
  db_port="$(read_env_var DB_PORT 13306)"

  printf "\n${C_BOLD}======================================================================${C_RESET}\n"
  printf "${C_GREEN} HỆ THỐNG ICPC C/C++ ONLINE JUDGE ĐÃ SẴN SÀNG HOẠT ĐỘNG!${C_RESET}\n"
  printf "${C_BOLD}======================================================================${C_RESET}\n"
  printf "  • Cổng Giảng Viên (Vue 3) : http://localhost:%s\n" "$lecturer_port"
  printf "  • Cổng Sinh Viên  (Vue 3) : http://localhost:%s\n" "$student_port"
  printf "  • Spring Boot API Health  : http://localhost:%s/api/v1/health\n" "$backend_port"
  printf "  • MariaDB 11.4 Port       : localhost:%s\n" "$db_port"
  printf -- "----------------------------------------------------------------------\n"
  printf "  • Tài khoản Giảng viên mẫu: GV1120009 / 123456\n"
  printf "  • Tài khoản Sinh viên mẫu : 22662381  / 123456 (hoặc 23652091 / 123456)\n"
  printf "  • Mật khẩu Contest mẫu #2 : ICPC2026\n"
  printf "${C_BOLD}======================================================================${C_RESET}\n\n"
}

usage() {
  cat <<EOF
Cách dùng: ./build-containers.sh <lệnh> [tham số]

Các lệnh chính:
  up          Build image và khởi chạy toàn bộ cụm container (MariaDB + Spring + 2 Vue)
  ps          Xem trạng thái, healthcheck và cổng của các container
  logs [svc]  Xem log thời gian thực của Spring Boot 'backend' (hoặc truyền: mariadb, web-lecturer, web-student, all)
  down        Dừng và gỡ container nhưng GIỮ NGUYÊN dữ liệu volume MariaDB
  clean       Dừng container và XÓA SẠCH volume dữ liệu DB cùng image build cục bộ

Các lệnh tiện ích bổ sung:
  restart     Khởi động lại nhanh toàn bộ cụm container
  rebuild     Build lại từ đầu (--no-cache) và khởi chạy lại toàn bộ cụm
  db-shell    Mở phiên làm việc tương tác MariaDB CLI bên trong container icpc-mariadb
  help        Hiển thị hướng dẫn này
EOF
}

cmd="${1:-help}"
shift || true

case "$cmd" in
  up)
    detect_docker
    ensure_env_file
    info "Đang build và khởi chạy toàn bộ cụm 4 container (MariaDB, Spring Boot C/C++ Judge, Vue Giảng viên, Vue Sinh viên)..."
    "${COMPOSE_CMD[@]}" up -d --build --remove-orphans
    ok "Đã khởi chạy cụm container."
    "${COMPOSE_CMD[@]}" ps
    print_endpoints
    ;;

  ps|status)
    detect_docker
    "${COMPOSE_CMD[@]}" ps
    ;;

  logs)
    detect_docker
    target_service="${1:-backend}"
    if [[ "$target_service" == "all" ]]; then
      info "Đang theo dõi log toàn bộ các container (Nhấn Ctrl+C để thoát)..."
      "${COMPOSE_CMD[@]}" logs -f --tail=150
    else
      info "Đang theo dõi log của service '${target_service}' (Nhấn Ctrl+C để thoát)..."
      "${COMPOSE_CMD[@]}" logs -f --tail=150 "$target_service"
    fi
    ;;

  down|stop)
    detect_docker
    info "Đang dừng các container (dữ liệu MariaDB vẫn được giữ nguyên trong volume)..."
    "${COMPOSE_CMD[@]}" down --remove-orphans
    ok "Đã dừng hệ thống an toàn (giữ dữ liệu DB)."
    ;;

  clean)
    detect_docker
    warn "Đang dừng toàn bộ container và XÓA SẠCH dữ liệu volume DB + ảnh build cục bộ..."
    "${COMPOSE_CMD[@]}" down -v --rmi local --remove-orphans
    ok "Đã dọn sạch toàn bộ container, mạng và dữ liệu volume DB."
    ;;

  restart)
    detect_docker
    info "Đang khởi động lại toàn bộ các container..."
    "${COMPOSE_CMD[@]}" restart "$@"
    "${COMPOSE_CMD[@]}" ps
    ;;

  rebuild)
    detect_docker
    ensure_env_file
    info "Đang build lại toàn bộ image (--no-cache) và khởi chạy lại cụm container..."
    "${COMPOSE_CMD[@]}" build --no-cache
    "${COMPOSE_CMD[@]}" up -d --force-recreate --remove-orphans
    "${COMPOSE_CMD[@]}" ps
    print_endpoints
    ;;

  db-shell)
    detect_docker
    ensure_env_file
    db_user="$(read_env_var MARIADB_USER oj_user)"
    db_pass="$(read_env_var MARIADB_PASSWORD oj_secret_2026)"
    db_name="$(read_env_var MARIADB_DATABASE icpc_oj_lms)"
    info "Đang mở MariaDB CLI tới database '${db_name}'..."
    "${COMPOSE_CMD[@]}" exec mariadb mariadb -u"$db_user" -p"$db_pass" --default-character-set=utf8mb4 "$db_name"
    ;;

  help|-h|--help)
    usage
    ;;

  *)
    err "Lệnh không hợp lệ: '$cmd'"
    usage
    exit 1
    ;;
esac
