# =============================================================================
# Stage 1: Build Spring Boot Fat JAR (Maven 3.9 + JDK 21 trên nền Ubuntu LTS)
# =============================================================================
FROM maven:3.9.9-eclipse-temurin-21-noble AS builder

WORKDIR /workspace

# Tải trước dependencies để tận dụng Docker layer cache
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline

# Biên dịch mã nguồn ứng dụng
COPY src ./src
ARG SKIP_TESTS=true
RUN mvn -B -ntp clean package -DskipTests=${SKIP_TESTS}

# =============================================================================
# Stage 2: Runtime JRE 21 + Trình biên dịch C11/C++17 (gcc / g++) cho Judge Engine
# =============================================================================
FROM eclipse-temurin:21-jre-noble AS runtime

ENV DEBIAN_FRONTEND=noninteractive \
    TZ=Asia/Ho_Chi_Minh \
    LANG=C.UTF-8 \
    LC_ALL=C.UTF-8

# Cài đặt bộ biên dịch gcc (C11), g++ (C++17), thư viện chuẩn C/C++ và curl cho healthcheck
RUN apt-get update && apt-get install -y --no-install-recommends \
        gcc \
        g++ \
        libc6-dev \
        curl \
        tzdata \
    && ln -snf /usr/share/zoneinfo/$TZ /etc/localtime \
    && echo $TZ > /etc/timezone \
    && gcc --version && g++ --version \
    && rm -rf /var/lib/apt/lists/*

# Tạo user không đặc quyền (non-root) và thư mục sandbox chấm thi riêng biệt
RUN groupadd --gid 10001 ojrunner \
    && useradd --uid 10001 --gid 10001 --create-home --shell /usr/sbin/nologin ojrunner \
    && mkdir -p /app /var/oj-sandbox \
    && chown -R 10001:10001 /app /var/oj-sandbox \
    && chmod 0700 /var/oj-sandbox

WORKDIR /app

COPY --from=builder --chown=10001:10001 /workspace/target/backend-service-1.0.0.jar /app/app.jar

USER 10001:10001

EXPOSE 8080

ENV SERVER_PORT=8080 \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.io.tmpdir=/var/oj-sandbox -Dfile.encoding=UTF-8"

HEALTHCHECK --interval=10s --timeout=5s --start-period=35s --retries=6 \
    CMD curl -fsS http://127.0.0.1:8080/api/v1/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
