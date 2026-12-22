FROM eclipse-temurin:25-jre
RUN apt-get update \
  && apt-get upgrade -y \
  && apt-get install -y --no-install-recommends curl \
  && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
  && useradd --system --uid 10001 app
ADD server/infrastructure/build/distributions/siga-bot.tar /opt/
USER app
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=3 \
  CMD curl -fs http://localhost:${SERVER_PORT:-8080}/health/ready || exit 1
CMD ["/opt/siga-bot/bin/siga-bot"]
