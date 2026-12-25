# ChatGPT Spring Boot Starter

A Spring Boot service that exposes an API to ChatGPT. Maven builds it, and Flox pins Temurin 22 and Maven in `.flox/`.

## Checks

Run inside `flox activate`. There are no hosted workflows.

- Before each push, after committing:
  `bellows verify --repository daily-coding-problem/chatgpt-springboot-starter --base origin/main --profile local`
  (Maven `clean package`, then `mvn test -Dspring.profiles.active=test`; no OpenAI call).
