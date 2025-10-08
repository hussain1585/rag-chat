# RAG Chat Storage Microservice
This microservice, built with Spring Boot and Gradle, is designed to securely store and manage chat histories and associated RAG (Retrieval-Augmented Generation) context. It utilizes an embedded H2 Database for data persistence, ensuring easy local setup.

🚀 Setup and Running Instructions
Prerequisites
1. Java 17+
2. Gradle (optional, the wrapper ./gradlew is included)

## How to Run the application

1. Local Setup (Without Docker)
### How To run all tests:
./gradlew test

### How To Run Application:
source .env
./gradlew bootRun
The service will be running at http://localhost:8081.

2. Docker Setup
### Build and Run:
docker-compose up --build -d
The service will be running at http://localhost:8081.

## 🔐 API Key Authentication
All APIs under /api/v1 are protected. You MUST include the X-API-KEY header in every request.

### Header Example:
X-API-KEY: rag-secret-development-key-1234567890

## ⚙️ H2 Database Access
The H2 database console is available for local debugging and inspection.

Detail

Value

DB Client URL

http://localhost:8081/h2-console

DB URL

jdbc:h2:mem:ragdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE

Username

sa

Password

password

Example SQL Query:

SELECT * FROM CHAT_SESSION_ENTITY

📋 Available API Endpoints
1. Session Management (/api/v1/sessions)
   These endpoints are used for creating, retrieving, updating, and deleting chat sessions.

Method

Path

Description

Request Body Example

POST

/api/v1/sessions

Creates a new chat session.

{"userId": "user-abc-123", "name": "First Conversation"}

GET

/api/v1/sessions/{userId}

Lists all sessions for a user. Supports pagination: ?page=0&size=10.

-

GET

/api/v1/session/{sessionId}

Retrieves a specific chat session by ID.

-

PUT

/api/v1/sessions/{sessionId}/rename

Renames a session.

{"name": "Updated Title"}

PUT

/api/v1/sessions/{sessionId}/favorite

Toggles favorite status.

{"isFavorite": true}

DELETE

/api/v1/sessions/{sessionId}

Deletes session and all messages (Transactional).

-

2. Message History (/api/v1/sessions/{sessionId}/messages)
   These endpoints manage the messages within an existing chat session.

Method

Path

Description

Request Body Example

POST

/api/v1/sessions/{sessionId}/messages

Adds a new message to the history.

{"sender": "USER", "content": "Hello."}

GET

/api/v1/sessions/{sessionId}/messages

Retrieves messages for a session. Supports pagination: ?page=0&size=20.

-

