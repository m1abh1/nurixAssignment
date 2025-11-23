📘 Job Processing System – README

A distributed, scalable job-processing system built using Spring Boot, MySQL, Scheduled Workers, Leasing, Retry Logic, Dead Letter Queue (DLQ), and a lightweight HTML + JS UI.

Note: Some UI code and parts of backend logic were generated with the help of Generative AI tools.

🏗️ 1. High-Level Design (HLD)
🎯 Goal

A resilient background processing service where clients submit “jobs” containing an operation to perform (uppercase/lowercase/reverse strings in this demo).
The system processes jobs asynchronously with:

Distributed leasing

Retry logic

Dead-Letter Queue

Idempotency

Rate limiting

Authentication

Full UI dashboard

🧱 System Architecture
┌─────────────────────┐
│  HTML + JS UI       │
│  (Job Dashboard)    │
└─────────┬───────────┘
│ REST API
▼
┌─────────────────────────────┐
│     Spring Boot Service     │
├─────────────┬──────────────┤
│ Filters      │ Controllers  │
│──────────────┼──────────────│
│ X-API-KEY Auth               │
│ X-Tenant-ID Rate Limit       │
│ Context ID (MDC)             │
└─────────────┬───────────────┘
▼
┌────────────────────────────────────────┐
│ JobService / WorkerService             │
│ - Create Jobs                          │
│ - Fetch Jobs                           │
│ - Retry Jobs                           │
│ - List Jobs                            │
│ - DLQ cleanup                          │
└────────────────────────────────────────┘

               ┌──────────────────────────────┐
               │   MySQL Database             │
               │ job_requests (main queue)    │
               │ dead_letter_jobs (DLQ)       │
               └──────────────────────────────┘

⚙️ Main Components
1. Filters
   Filter	Responsibility
   AuthFilter	Validates X-API-KEY
   RateLimitFilter	Per-tenant rate limiting
   ContextIdFilter	Generates request-scoped contextId for logs
2. Job Lifecycle
   (Client) → API → job_requests → Worker → Retry/Success/Error → DLQ

Flow:

Client submits a job with:

JSON payload

Headers: X-API-KEY, X-Tenant-ID

API validates headers.

Job stored in job_requests.

Scheduled Worker runs every few seconds:

Picks eligible jobs using FOR UPDATE SKIP LOCKED

Applies leasing to avoid duplicate processing

Marks jobs running

Processes them in a thread pool

Each job randomly lands into:

COMPLETED

RETRY

ERROR

A second scheduled task (DLQ Cleanup) moves permanently failed jobs into:

dead_letter_jobs

Deletes them from main table

UI polls backend every 5s to update dashboard.

3. Dead-Letter Queue (DLQ)

Jobs are moved to DLQ if:

status = ERROR

OR retries >= maxRetries

AND lease is expired or not held

DLQ entries store:

Original request payload

Error message

Original timestamps

Unique DLQ ID

DLQ endpoints allow UI to show and inspect failed jobs.

🧩 2. Low-Level Design (LLD)
📄 Database Schema
Table: job_requests
Column	Purpose
id (UUID)	Job ID
tenantId	Multi-tenant isolation
idempotencyKey	Prevent duplicate jobs
requestPayload (JSON)	OperationRequest
status	PENDING/RUNNING/RETRY/ERROR/COMPLETED
retries / maxRetries	Retry logic
delayIntervalSeconds	Backoff
nextPollingAt	For retry scheduling
leaseOwner	Worker that owns the lease
leaseUntil	Lease expiration
errorMessage	Error reason
result	Success result
Table: dead_letter_jobs
Column	Purpose
id (UUID)	DLQ entry ID
jobId	Original job ID
requestPayload	Input payload
errorMessage	Reason
createdAt	Original creation time
movedToDlqAt	When moved to DLQ
🧠 Worker Leasing Logic
Acquire jobs
FOR UPDATE SKIP LOCKED


Prevents competing workers from processing the same job.

Leasing
UPDATE job_requests
SET lease_owner = <worker>,
lease_until = NOW() + INTERVAL X SECOND

Worker Processing Outcomes
Random Value	Outcome
1–4	Completed
5–7	Retry (increment counter)
8–10	Error
🔁 Scheduled Tasks
1. Worker Task (Job Processing)

Runs every few seconds:

acquire jobs → lease → execute → update status

2. Cleanup Task (DLQ Movement)

Moves failed jobs to DLQ and deletes from main table.

🚀 3. REST API Endpoints
Job Endpoints
Method	Endpoint	Purpose
POST	/api/jobs	Create new job
GET	/api/jobs/{id}	Fetch job details
POST	/api/jobs/{id}/retry	Retry failed job
GET	/api/jobs?status=&tenantId=	Filter jobs
DLQ Endpoints
Method	Endpoint	Purpose
GET	/api/dlq?tenantId=	List DLQ entries
GET	/api/dlq/{id}	DLQ detail
🖥 4. UI (HTML + JS)

A simple Vanilla HTML + JS application served from a static host.

Features:

Login screen (API Key + Tenant ID)

Auto-polling every 5 seconds

Create jobs

Filter by:

Tenant scope (My / All)

Status

View active and failed jobs

Retry error jobs

Switch between:

Active Jobs

Dead Letter Jobs (DLQ)

Notes:

UI logic was generated with help from Generative AI tools.

The UI is intentionally lightweight to focus on backend processing mechanics.

🔒 5. Authentication & Rate Limiting
AuthFilter

Validates:

X-API-KEY = configured key


If missing → 401 Unauthorized

RateLimitFilter

Validates:

X-Tenant-ID = tenant making the request


Per-tenant token bucket or sliding window implementation.

If exceeded → 429 Too Many Requests

ContextIdFilter

Generates a UUID per request:

MDC.put("contextId", <uuid>)


Useful for tracing logs across distributed processes.

⚙️ 6. Worker Service (Core Processing)
WorkerServiceImpl

Uses a configurable thread-pool

Leases jobs

Processes them concurrently

Handles retries & error marking

Pseudo-flow:

execute():
jobs = acquireJobs()
for job in jobs:
submit to thread pool

processJob(job):
random = 1–10
if 1–4 → COMPLETED
if 5–7 → RETRY
if 8–10 → ERROR

🧼 7. Cleanup Service (DLQ Movement)

Runs periodically:

select errored or max-retry jobs
copy → dead_letter_jobs
delete from job_requests


Ensures main job table stays clean.

🧪 8. Idempotency

A job submission includes:

idempotencyKey + tenantId


Backend prevents duplicates using:

boolean existsByTenantIdAndIdempotencyKey(...)


This ensures repeated client requests don't enqueue duplicate work.

📦 9. Tech Stack

Spring Boot

MySQL 8

ExecutorService Thread Pool

Spring Scheduled Tasks

JPA + Native Queries

HTML + Vanilla JS UI

GenAI assisted coding

Logging MDC & Filters

Rate Limiter

🧭 10. How to Run
Backend
mvn clean install
mvn spring-boot:run


App runs on:

http://localhost:8080

UI

Open index.html via Live Server or simple static host:

http://localhost:5500


Enter:

API Key (secret-key)

Tenant ID

Dashboard loads automatically.

🙌 11. GenAI Usage Note

Portions of this project — including:

HTML/JS UI code

Some backend scaffolding

README structure

were written with assistance from Generative AI tools.

However, the system design, architecture decisions, and end-to-end wiring were authored manually.