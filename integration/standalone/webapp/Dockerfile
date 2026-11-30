FROM debian:bookworm-slim
LABEL org.opencontainers.image.licenses="AGPL-3.0-only"
ARG jdbc_url
ARG jdbc_user
ARG jdbc_password
ARG flyway_user
ARG flyway_password
ARG flyway_out_of_order=false
ARG kafka_bootstrap_address
ARG kafka_consumer_group_id
ARG telemetry_topic=Telemetry
ARG vpa_heartbeat_topic=Heartbeat
ARG vpa_start_topic=Startup
ARG vpa_stream_status_topic=StreamStatus
ARG vpa_analytics_settings_topic=Analytic
ARG vpa_poison_pill_topic=PoisonPill
ARG vpa_error_topic=VpaErrorTopic
ARG license_file_path="/etc/nct-license/license.nct"
ARG admin_password_change=false
ENV JDBC_URL=$jdbc_url
ENV JDBC_USER=$jdbc_user
ENV JDBC_PASSWORD=$jdbc_password
ENV FLYWAY_USER=$flyway_user
ENV FLYWAY_PASSWORD=$flyway_password
ENV FLYWAY_OUT_OF_ORDER=$flyway_out_of_order
ENV KAFKA_BOOTSTRAP_ADDRESS=$kafka_bootstrap_address
ENV KAFKA_CONSUMER_GROUP_ID=$kafka_consumer_group_id
ENV TELEMETRY_TOPIC=$telemetry_topic
ENV VPA_HEARTBEAT_TOPIC=$vpa_heartbeat_topic
ENV VPA_START_TOPIC=$vpa_start_topic
ENV VPA_STREAM_STATUS_TOPIC=$vpa_stream_status_topic
ENV VPA_ANALYTICS_SETTINGS_TOPIC=$vpa_analytics_settings_topic
ENV VPA_POISON_PILL_TOPIC=$vpa_poison_pill_topic
ENV VPA_ERROR_TOPIC=$vpa_error_topic
ENV LICENSE_FILE_PATH=$license_file_path
ENV ADMIN_PASSWORD_CHANGE=$admin_password_change

RUN apt update -y \
    && apt upgrade -y \
    && apt install -y  \
      curl \
      ffmpeg \
      openjdk-17-jre-headless

WORKDIR /app
COPY build/libs/nct-integration-standalone.jar /app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/nct-integration-standalone.jar"]

HEALTHCHECK --interval=5s --timeout=5s --start-period=15s --retries=60 \
    CMD curl localhost:8080/actuator/health | grep UP || exit 1