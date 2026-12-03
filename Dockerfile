# Spring Boot image for listing-service — as cpp-context-listing-courtscheduler main.
# The ADO `cp-gh-artifact-to-acr` pipeline lands the published fat jar in build/libs/ and runs
# `docker build` from the repo root, replacing $BASE_IMAGE with crmdvrepo01.azurecr.io/<baseImage>.
#   "agentDemand": "ubuntu-j25", "baseImage": "hmcts/apm-services:25-jre"
# The legacy WildFly image (docker/Dockerfile_listing-service) is untouched until cutover.
ARG BASE_IMAGE
FROM ${BASE_IMAGE:-eclipse-temurin:25-jre}

# curl is useful for in-pod debugging and for the actuator health probe in deployment manifests.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd -r app && useradd -r -g app app
WORKDIR /app

COPY docker/startup.sh /app/
COPY build/libs/*.jar /app/

USER app
ENTRYPOINT ["/bin/sh","./startup.sh"]
