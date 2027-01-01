<h1>
  <img src="brand/logo.svg" width="44" height="44" align="absmiddle" alt=""> ChatGPT Starter
</h1>

<p>
  <picture>
    <source media="(prefers-reduced-motion: reduce)" srcset="brand/banner.png">
    <img src="brand/banner.gif" width="800" alt="ChatGPT Starter, an HTTP API in front of OpenAI: the controller code beside the request each address takes, to send a message, continue a chat and make an image.">
  </picture>
</p>

<p>
  <a href="src/main/java"><img src="https://img.shields.io/badge/Java%2022-code-FFCDB8?style=flat-square&labelColor=17121F&logo=openjdk&logoColor=FFCDB8" alt="Written in Java 22"></a>
  <a href="pom.xml"><img src="https://img.shields.io/badge/Spring%20Boot%203-server-FFCDB8?style=flat-square&labelColor=17121F&logo=springboot&logoColor=FFCDB8" alt="Runs on Spring Boot 3"></a>
  <a href="pom.xml"><img src="https://img.shields.io/badge/Maven-build-FFCDB8?style=flat-square&labelColor=17121F&logo=apachemaven&logoColor=FFCDB8" alt="Built with Maven"></a>
  <a href="Dockerfile"><img src="https://img.shields.io/badge/Docker-run-FFCDB8?style=flat-square&labelColor=17121F&logo=docker&logoColor=FFCDB8" alt="Runs in Docker"></a>
  <a href=".flox/env/manifest.toml"><img src="https://img.shields.io/badge/Flox-dev%20env-FFCDB8?style=flat-square&labelColor=17121F" alt="Developed and checked with Flox"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/PolyForm%20Shield%201.0.0-license-FFCDB8?style=flat-square&labelColor=17121F" alt="PolyForm Shield 1.0.0 license"></a>
</p>

ChatGPT Service is a modular service that exposes an API to interact with ChatGPT.

## Table of Contents

- [Features](#features)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Configuration](#configuration)
- [Usage](#usage)
- [License](#license)

## Features

- **API Endpoints**: Provides endpoints to send interact with ChatGPT.
- **Docker Support**: Can be run in a Docker container.
- **Logging**: Logs information to the console.
- **Testing**: Includes unit tests for the service.

## Prerequisites

Before you begin, ensure you have met the following requirements:

- Docker and Docker Compose installed on your machine.
- Java 22 or higher installed on your machine.
- Maven installed on your machine.

## Installation

**Clone the Repository**

```sh
git clone https://github.com/daily-coding-problem/chatgpt-springboot-starter.git
cd chatgpt-springboot-starter
```

**Install Dependencies**

```sh
mvn -ntp dependency:go-offline
```

**Setup Docker**

If you would like to use Docker, ensure Docker and Docker Compose are installed on your machine. If not, follow the installation guides for [Docker](https://docs.docker.com/get-docker/) and [Docker Compose](https://docs.docker.com/compose/install/).

**Build Docker Images**

```sh
docker compose build chatgpt-service
```

## Configuration

**Environment Variables**

Create a `.env` file in the project root with the content found in the [`.env.example`](/.env.example) file, and set `OPENAI_API_KEY` to your OpenAI key. Docker Compose reads this file.

**Service Token**

Each call is billed to your OpenAI key, so the service answers only callers that send a secret you choose. Set `DCP_SERVICE_TOKEN` in `.env` to a long random value, such as the output of `openssl rand -hex 32`, and never commit it. Every request needs this header:

```
Authorization: Bearer <DCP_SERVICE_TOKEN>
```

Any other request is answered `401` and nothing is sent to OpenAI. While `DCP_SERVICE_TOKEN` is unset or empty, every request is refused.

## Usage

Start the service with Docker:

```sh
docker compose up -d chatgpt-service && docker compose logs -f chatgpt-service
```

Or without Docker, where `.env` is not read by itself:

```sh
set -a && . ./.env && set +a
mvn spring-boot:run
```

Then send a message. With Docker the port is 8081; without it, 8080:

```sh
set -a && . ./.env && set +a
curl -H "Authorization: Bearer $DCP_SERVICE_TOKEN" -H "Content-Type: text/plain" \
  -d "Explain recursion briefly." http://localhost:8081/api/v1/chatgpt/sendMessage
```

Both ways of starting the service answer only on the computer that runs it. Without Docker, set `SERVER_ADDRESS=0.0.0.0` to let other devices call it. The service speaks plain HTTP, so put HTTPS in front of it on any network where others could read the token.

## Running Tests

Run the tests with the following command:

```sh
mvn test -Dspring.profiles.active=test
```

Run the local checks with [Bellows](https://github.com/cinderwood-labs/bellows) from inside `flox activate`. The Flox environment provides Temurin 22 and Maven. The checks build with `mvn clean package`, then run the tests, and make no call to OpenAI:

```sh
bellows verify --repository daily-coding-problem/chatgpt-springboot-starter --base origin/main --profile local
```

The hosted GitHub Actions check this replaces ran on an Ubuntu runner for every push and pull request to `main`, showed its result beside the pull request, and started by itself. Bellows runs only when you run it, on your own computer, and posts no status to GitHub.

## License

This project is licensed under the [PolyForm Shield License 1.0.0](https://polyformproject.org/licenses/shield/1.0.0/) -- see [LICENSE](LICENSE) for details.
