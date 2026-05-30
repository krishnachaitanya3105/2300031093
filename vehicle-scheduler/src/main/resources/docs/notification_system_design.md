# Notification System Design - AffordMed

**Document Version:** 1.0  
**Last Updated:** 2026-05-30  
**Status:** Complete Design & Implementation Plan

---

## Executive Summary

This document outlines a comprehensive notification system for AffordMed, covering REST API design, storage architecture, query optimization, performance improvements, reliable bulk notification processing, and priority inbox implementation.

---

## Stage 1: REST API Design

### API Endpoints

#### 1. Get All Notifications
```
GET /notifications
Headers: Authorization: Bearer <token>
Query Parameters:
  - page: int (default: 0)
  - limit: int (default: 20, max: 100)
  - filter: string (optional: "read", "unread", "all")
  - sort: string (default: "createdAt", options: "createdAt", "updatedAt", "priority")
  - order: string (default: "DESC", options: "ASC", "DESC")

Response (200 OK):
{
  "status": "success",
  "data": {
    "notifications": [
      {
        "id": 1042,
        "type": "PLACEMENT",
        "title": "Placement Offer from TechCorp",
        "content": "Congratulations! You have been selected for placement.",
        "isRead": false,
        "recipientId": 1042,
        "createdAt": "2026-05-30T10:30:00Z",
        "updatedAt": "2026-05-30T10:30:00Z"
      }
    ],
    "pagination": {
      "page": 0,
      "limit": 20,
      "total": 150,
      "hasMore": true,
      "pageCount": 8
    }
  }
}

Error (401 Unauthorized):
{
  "status": "error",
  "errorCode": "UNAUTHORIZED",
  "message": "Invalid or missing authorization token"
}

Error (400 Bad Request):
{
  "status": "error",
  "errorCode": "INVALID_PARAMETERS",
  "message": "Invalid pagination parameters",
  "details": "Limit must be between 1 and 100"
}
```

#### 2. Get Notification by ID
```
GET /notifications/{notificationId}
Headers: Authorization: Bearer <token>
Path Parameters:
  - notificationId: long (required)

Response (200 OK):
{
  "status": "success",
  "data": {
    "id": 1042,
    "type": "PLACEMENT",
    "title": "Placement Offer from TechCorp",
    "content": "Congratulations! You have been selected for placement.",
    "isRead": false,
    "recipientId": 1042,
    "createdAt": "2026-05-30T10:30:00Z",
    "updatedAt": "2026-05-30T10:30:00Z"
  }
}

Error (404 Not Found):
{
  "status": "error",
  "errorCode": "NOTIFICATION_NOT_FOUND",
  "message": "Notification with ID 1042 not found"
}
```

#### 3. Get Notifications for User
```
GET /notifications/recipient/{recipientId}
Headers: Authorization: Bearer <token>
Path Parameters:
  - recipientId: long (required)
Query Parameters:
  - page: int (default: 0)
  - limit: int (default: 20)
  - filter: string (optional: "read", "unread", "all")

Response (200 OK):
{
  "status": "success",
  "data": {
    "recipientId": 1042,
    "notifications": [
      {
        "id": 1,
        "type": "PLACEMENT",
        "title": "Placement Offer",
        "isRead": false,
        "createdAt": "2026-05-30T10:30:00Z"
      },
      {
        "id": 2,
        "type": "RESULT",
        "title": "Exam Result Published",
        "isRead": true,
        "createdAt": "2026-05-28T14:15:00Z"
      }
    ],
    "totalCount": 42,
    "unreadCount": 15
  }
}
```

#### 4. Mark Notification as Read
```
PUT /notifications/{notificationId}/read
Headers: Authorization: Bearer <token>
Content-Type: application/json
Path Parameters:
  - notificationId: long (required)
Body:
{
  "isRead": true
}

Response (200 OK):
{
  "status": "success",
  "data": {
    "id": 1042,
    "isRead": true,
    "updatedAt": "2026-05-30T11:45:00Z"
  }
}
```

#### 5. Mark Notification as Unread
```
PUT /notifications/{notificationId}/unread
Headers: Authorization: Bearer <token>
Path Parameters:
  - notificationId: long (required)

Response (200 OK):
{
  "status": "success",
  "data": {
    "id": 1042,
    "isRead": false,
    "updatedAt": "2026-05-30T11:45:00Z"
  }
}
```

#### 6. Delete Notification
```
DELETE /notifications/{notificationId}
Headers: Authorization: Bearer <token>
Path Parameters:
  - notificationId: long (required)

Response (204 No Content)

Error (404 Not Found):
{
  "status": "error",
  "errorCode": "NOTIFICATION_NOT_FOUND",
  "message": "Notification not found"
}
```

#### 7. Bulk Notify Multiple Recipients
```
POST /notifications/bulk
Headers: Authorization: Bearer <token>
Content-Type: application/json
Body:
{
  "type": "PLACEMENT",
  "title": "Important Placement Update",
  "content": "Company XYZ is offering internships",
  "recipientIds": [1042, 1043, 1044, 1045],
  "priority": "HIGH",
  "metadata": {
    "companyId": 102,
    "campaignId": "camp-2026-05"
  }
}

Response (202 Accepted):
{
  "status": "success",
  "message": "Bulk notification job accepted",
  "data": {
    "jobId": "bulk-job-uuid-12345",
    "totalRecipients": 4,
    "status": "QUEUED",
    "createdAt": "2026-05-30T12:00:00Z"
  }
}
```

#### 8. Get Bulk Notification Job Status
```
GET /notifications/bulk/{jobId}
Headers: Authorization: Bearer <token>
Path Parameters:
  - jobId: string (required)

Response (200 OK):
{
  "status": "success",
  "data": {
    "jobId": "bulk-job-uuid-12345",
    "totalRecipients": 4,
    "successCount": 4,
    "failureCount": 0,
    "jobStatus": "COMPLETED",
    "createdAt": "2026-05-30T12:00:00Z",
    "completedAt": "2026-05-30T12:00:15Z",
    "results": {
      "successful": [1042, 1043, 1044, 1045],
      "failed": []
    }
  }
}
```

#### 9. Get User Notification Preferences
```
GET /notifications/preferences/{recipientId}
Headers: Authorization: Bearer <token>
Path Parameters:
  - recipientId: long (required)

Response (200 OK):
{
  "status": "success",
  "data": {
    "recipientId": 1042,
    "preferences": {
      "emailNotifications": true,
      "pushNotifications": true,
      "smsNotifications": false,
      "notificationTypes": {
        "PLACEMENT": true,
        "RESULT": true,
        "EVENT": true,
        "ANNOUNCEMENT": true
      },
      "quietHours": {
        "enabled": true,
        "startTime": "22:00",
        "endTime": "08:00",
        "timezone": "Asia/Kolkata"
      },
      "frequency": "REAL_TIME",
      "lastUpdated": "2026-05-25T10:00:00Z"
    }
  }
}
```

#### 10. Update User Notification Preferences
```
PUT /notifications/preferences/{recipientId}
Headers: Authorization: Bearer <token>
Content-Type: application/json
Path Parameters:
  - recipientId: long (required)
Body:
{
  "emailNotifications": true,
  "pushNotifications": true,
  "smsNotifications": false,
  "notificationTypes": {
    "PLACEMENT": true,
    "RESULT": false,
    "EVENT": true
  }
}

Response (200 OK):
{
  "status": "success",
  "data": {
    "recipientId": 1042,
    "preferences": {
      "emailNotifications": true,
      "pushNotifications": true,
      "smsNotifications": false,
      "notificationTypes": {
        "PLACEMENT": true,
        "RESULT": false,
        "EVENT": true
      },
      "lastUpdated": "2026-05-30T12:05:00Z"
    }
  }
}
```

#### 11. Get Top Priority Notifications (MIN-HEAP IMPLEMENTATION)
```
GET /notifications/top-priority/{recipientId}
Headers: Authorization: Bearer <token>
Path Parameters:
  - recipientId: long (required)

Response (200 OK):
{
  "status": "success",
  "message": "Top priority notifications retrieved successfully",
  "data": {
    "recipientId": 1042,
    "topNotifications": [
      {
        "id": 1042,
        "type": "PLACEMENT",
        "title": "Placement Offer from TechCorp",
        "content": "You are selected for placement",
        "isRead": false,
        "createdAt": "2026-05-30T10:30:00Z",
        "priorityScore": 3000845,
        "typePriority": 3
      },
      {
        "id": 1041,
        "type": "RESULT",
        "title": "Exam Results Published",
        "content": "Your exam results are available",
        "isRead": false,
        "createdAt": "2026-05-29T14:20:00Z",
        "priorityScore": 2000800,
        "typePriority": 2
      },
      {
        "id": 1040,
        "type": "EVENT",
        "title": "Campus Recruitment Drive",
        "content": "Internship fair on 2026-06-15",
        "isRead": false,
        "createdAt": "2026-05-28T09:00:00Z",
        "priorityScore": 1000600,
        "typePriority": 1
      }
    ],
    "totalUnreadCount": 15,
    "returnedCount": 3,
    "algorithmComplexity": "Min-Heap based Top-K Selection - O(n*log(k)) where n=notifications, k=10"
  }
}
```

### API Headers

All requests must include:
```
Authorization: Bearer <jwt-token>
Content-Type: application/json (for POST/PUT)
Accept: application/json
X-Request-ID: <unique-request-id> (optional, for tracing)
```

### Error Response Format

All error responses follow this structure:
```json
{
  "status": "error",
  "errorCode": "ERROR_CODE",
  "message": "Human-readable error message",
  "details": "Additional details (optional)",
  "timestamp": "2026-05-30T12:00:00Z",
  "requestId": "request-id-uuid"
}
```

---

## Stage 2: Storage Architecture

### PostgreSQL vs MongoDB Comparison

| Aspect | PostgreSQL | MongoDB |
|--------|-----------|---------|
| **Data Type** | Relational | Document-oriented |
| **Schema** | Fixed schema | Flexible schema |
| **Transactions** | ACID compliance | ACID (multi-doc since 4.0) |
| **Scalability** | Vertical scaling preferred | Horizontal sharding built-in |
| **Query Language** | SQL | MongoDB Query Language |
| **Complex Joins** | Excellent | Limited |
| **Indexing** | B-tree, BRIN | B-tree, Hash, Text |
| **Use Case** | Structured data, Analytics | High-scale, Flexible data |

### **RECOMMENDATION: PostgreSQL**

**Why PostgreSQL?**

1. **Structured Notification Model**: Notifications have well-defined fields (id, type, title, content, recipientId, timestamps, read status)
2. **ACID Compliance**: Critical for marking notifications as read/unread atomically
3. **Complex Queries**: Filtering by type, read status, and date ranges requires efficient filtering
4. **Strong Consistency**: Ensure read/unread state is consistent across requests
5. **Cost Effective**: Single PostgreSQL instance sufficient for initial scale, with replication for HA

### PostgreSQL Schema Design

```sql
-- Notifications Table
CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(50) NOT NULL,
        CONSTRAINT check_type CHECK (type IN ('PLACEMENT', 'RESULT', 'EVENT')),
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    recipient_id BIGINT NOT NULL,
    is_read BOOLEAN DEFAULT FALSE NOT NULL,
    priority VARCHAR(20) DEFAULT 'NORMAL',
        CONSTRAINT check_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'CRITICAL')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    deleted_at TIMESTAMP NULL,
    metadata JSONB,
    source_id BIGINT,
    campaign_id VARCHAR(100),
    
    CONSTRAINT fk_recipient FOREIGN KEY (recipient_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Notification Preferences Table
CREATE TABLE notification_preferences (
    id BIGSERIAL PRIMARY KEY,
    recipient_id BIGINT NOT NULL UNIQUE,
    email_notifications BOOLEAN DEFAULT TRUE,
    push_notifications BOOLEAN DEFAULT TRUE,
    sms_notifications BOOLEAN DEFAULT FALSE,
    notification_type_placement BOOLEAN DEFAULT TRUE,
    notification_type_result BOOLEAN DEFAULT TRUE,
    notification_type_event BOOLEAN DEFAULT TRUE,
    quiet_hours_enabled BOOLEAN DEFAULT FALSE,
    quiet_hours_start TIME,
    quiet_hours_end TIME,
    timezone VARCHAR(50) DEFAULT 'UTC',
    frequency VARCHAR(50) DEFAULT 'REAL_TIME',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    
    CONSTRAINT fk_recipient FOREIGN KEY (recipient_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Bulk Notification Jobs Table
CREATE TABLE bulk_notification_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    notification_type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    total_recipients INTEGER NOT NULL,
    success_count INTEGER DEFAULT 0,
    failure_count INTEGER DEFAULT 0,
    job_status VARCHAR(50) DEFAULT 'QUEUED',
        CONSTRAINT check_job_status CHECK (job_status IN ('QUEUED', 'IN_PROGRESS', 'COMPLETED', 'FAILED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    completed_at TIMESTAMP NULL,
    created_by BIGINT,
    metadata JSONB,
    
    CONSTRAINT fk_created_by FOREIGN KEY (created_by) REFERENCES users(id)
);

-- Bulk Notification Recipients Mapping
CREATE TABLE bulk_notification_recipients (
    id BIGSERIAL PRIMARY KEY,
    job_id UUID NOT NULL,
    recipient_id BIGINT NOT NULL,
    notification_id BIGINT,
    status VARCHAR(50) DEFAULT 'PENDING',
        CONSTRAINT check_status CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    error_message TEXT,
    attempted_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    
    CONSTRAINT fk_job FOREIGN KEY (job_id) REFERENCES bulk_notification_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipient FOREIGN KEY (recipient_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE SET NULL
);

-- Notification Read History (Audit)
CREATE TABLE notification_read_history (
    id BIGSERIAL PRIMARY KEY,
    notification_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    action VARCHAR(50),
        CONSTRAINT check_action CHECK (action IN ('READ', 'UNREAD')),
    performed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    
    CONSTRAINT fk_notification FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipient FOREIGN KEY (recipient_id) REFERENCES users(id) ON DELETE CASCADE
);
```

### Indexes Strategy

```sql
-- Critical Index: Most common query (recipient unread notifications)
CREATE INDEX idx_notifications_recipient_read ON notifications(recipient_id, is_read) 
    WHERE deleted_at IS NULL;

-- Query Filter: Timestamp-based filtering
CREATE INDEX idx_notifications_recipient_created ON notifications(recipient_id, created_at DESC) 
    WHERE deleted_at IS NULL AND is_read = false;

-- Type filtering
CREATE INDEX idx_notifications_type_recipient ON notifications(recipient_id, type) 
    WHERE deleted_at IS NULL;

-- Composite: For sorting and filtering
CREATE INDEX idx_notifications_recipient_type_created ON notifications(recipient_id, type, created_at DESC) 
    WHERE deleted_at IS NULL;

-- Partial index for active notifications
CREATE INDEX idx_notifications_active ON notifications(recipient_id, created_at DESC) 
    WHERE deleted_at IS NULL AND is_read = false;

-- JSONB metadata searches
CREATE INDEX idx_notifications_metadata ON notifications USING GIN(metadata) 
    WHERE deleted_at IS NULL;

-- Bulk job status tracking
CREATE INDEX idx_bulk_jobs_status_created ON bulk_notification_jobs(job_status, created_at DESC);

-- User preferences lookups
CREATE INDEX idx_user_preferences_recipient ON notification_preferences(recipient_id);
```

### Partitioning Strategy

For very large datasets (>100M notifications), implement time-based partitioning:

```sql
-- Range partitioning by created_at (monthly)
CREATE TABLE notifications (
    id BIGSERIAL,
    recipient_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    ...
) PARTITION BY RANGE (DATE_TRUNC('month', created_at));

-- Create partitions for past 12 months
CREATE TABLE notifications_2025_06 PARTITION OF notifications
    FOR VALUES FROM ('2025-06-01') TO ('2025-07-01');

CREATE TABLE notifications_2025_07 PARTITION OF notifications
    FOR VALUES FROM ('2025-07-01') TO ('2025-08-01');

-- Quarterly partitions for operational data (current quarter)
CREATE TABLE notifications_2026_q2 PARTITION OF notifications
    FOR VALUES FROM ('2026-04-01') TO ('2026-07-01');
```

### Table Statistics

**Estimated Growth**:
- Users: 100,000
- Notifications per user per month: 50-100
- Monthly notifications: 5-10 million
- Annual: 60-120 million notifications
- Storage: ~15-30 GB/year (assuming ~250 bytes per notification)

---

## Stage 3: Query Optimization

### Original Query Analysis

```sql
SELECT *
FROM notifications
WHERE recipientId = 1042
AND isRead = false
ORDER BY createdAt DESC;
```

**Problems with Original Query:**

1. **SELECT ***: Fetches all columns (unnecessary overhead)
   - Solution: Select only required columns

2. **Missing Index**: No index on (recipientId, isRead) combination
   - Row filtering is slow without index
   - Query must scan millions of rows

3. **Computation Cost**:
   - Without index: Full table scan O(n)
   - With index: Index range scan O(log n + m) where m = matching rows

4. **Column Selection Impact**:
   - Transferring unnecessary data over network
   - Increases memory pressure

### Optimized Query

```sql
-- Optimized Query
SELECT 
    id,
    type,
    title,
    recipient_id,
    is_read,
    created_at,
    updated_at
FROM notifications
WHERE recipient_id = 1042
    AND is_read = false
    AND deleted_at IS NULL
ORDER BY created_at DESC
LIMIT 20;

-- EXPLAIN PLAN (with proper indexes):
-- Index Scan using idx_notifications_recipient_read on notifications
-- Index Cond: (recipient_id = 1042 AND is_read = false)
-- Filter: (deleted_at IS NULL)
-- Sort: created_at DESC
-- Limit: 20
```

**Performance Improvement:**
- Before: ~5000-10000 ms (full table scan)
- After: ~10-50 ms (index range scan)
- **Improvement: 100-1000x faster**

### Query for Placement Notifications in Last 7 Days

```sql
SELECT 
    id,
    type,
    title,
    content,
    recipient_id,
    is_read,
    created_at
FROM notifications
WHERE recipient_id = 1042
    AND type = 'PLACEMENT'
    AND created_at >= NOW() - INTERVAL '7 days'
    AND deleted_at IS NULL
ORDER BY created_at DESC;

-- Supporting Index
CREATE INDEX idx_placement_7days ON notifications(recipient_id, type, created_at DESC)
    WHERE type = 'PLACEMENT' AND deleted_at IS NULL;
```

### Index Selectivity Analysis

| Column | Selectivity | Recommendation |
|--------|-------------|-----------------|
| recipientId | HIGH (1-5% of total) | **Index Required** |
| isRead | LOW (50% true, 50% false) | **Composite Index** |
| type | MEDIUM (25% each) | **Composite Index** |
| createdAt | HIGH (distributed) | **Sort Index** |

**Why Not Index Every Column?**

1. **Write Overhead**: Every INSERT/UPDATE maintains all indexes
2. **Storage Bloat**: Each index consumes disk space
3. **Diminishing Returns**: After 4-5 indexes, query optimization plateaus
4. **Selectivity Loss**: Low-selectivity columns (like isRead at 50%) don't reduce result set effectively

**Indexing Strategy Summary:**
- ✅ Index high-selectivity columns (recipientId, createdAt, type)
- ✅ Create composite indexes for frequently-combined filters
- ❌ Don't index low-selectivity boolean columns alone
- ❌ Don't index columns used in aggregations without benefit
- ✅ Use partial indexes to exclude soft-deleted records

### Query Execution Cost Comparison

**Without Indexes (Full Table Scan):**
```
Estimated Cost: 10,000 - 50,000 (arbitrary units)
I/O Operations: 50,000+ page reads
Time: 5-10 seconds
```

**With Proper Indexes:**
```
Estimated Cost: 10 - 50
I/O Operations: 50-100 page reads (mostly cached)
Time: 10-100 milliseconds
```

---

## Stage 4: Performance Improvements

### Challenge: Notification Fetch Overload

**Scenario:**
- 100,000 users
- Each user requests notifications simultaneously
- Database receives 100k concurrent queries
- Each query scans 50+ MB of data
- System overload, latency increases to 30+ seconds

### Solution 1: Redis Cache Layer

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       ▼
┌─────────────────────┐
│  API Layer          │  Check Cache
│  (Check Redis)      │◄──────────────┐
└──────┬──────────────┘               │
       │                              │
       ├─ Hit (return) ──────────────>│ Cache Hit (50ms)
       │                              │
       └─ Miss                        │
          │                           │
          ▼                           │
       ┌──────────┐                  │
       │PostgreSQL├──────────┐       │
       │Database  │          │       │
       └──────────┘          │       │
                             ▼       │
                        ┌────────┐   │
                        │ Redis  ├──>│ Cache Miss (200ms) + Store
                        │ Cache  │   │
                        └────────┘   │
```

**Implementation:**

```java
// Cache Key Strategy
String cacheKey = "notifications:" + recipientId + ":" + isRead;
int ttl = 5 * 60; // 5 minutes

// Check Cache
List<Notification> cached = redisTemplate.opsForValue().get(cacheKey);
if (cached != null) {
    return cached; // 50ms
}

// Fetch from DB
List<Notification> notifications = notificationRepository
    .findByRecipientIdAndIsRead(recipientId, false);

// Store in Cache with TTL
redisTemplate.opsForValue().set(cacheKey, notifications, 
    Duration.ofMinutes(5)); // Expires after 5 min

return notifications;
```

**Benefits:**
- 98% cache hit rate for active users
- Response time: 50ms vs 200ms
- Database load: -60%
- Cost savings: Fewer DB connections needed

**Tradeoffs:**
- Stale data (5-minute delay)
- Additional infrastructure (Redis server)
- Memory usage: ~500MB-2GB for full cache

---

### Solution 2: Pagination with Cursor-Based Navigation

**Problem with Offset Pagination:**
```sql
SELECT * FROM notifications 
WHERE recipient_id = 1042 
OFFSET 10000 LIMIT 20;  -- Scans first 10,000 rows, then selects 20
```

**Cursor-Based Pagination (Better):**
```sql
-- First request
SELECT * FROM notifications 
WHERE recipient_id = 1042 
  AND created_at < '2026-05-30T10:30:00Z'  -- Cursor
ORDER BY created_at DESC 
LIMIT 20;

-- Next page request uses cursor (notificationId = 1000)
SELECT * FROM notifications 
WHERE recipient_id = 1042 
  AND created_at < (SELECT created_at FROM notifications WHERE id = 1000)
ORDER BY created_at DESC 
LIMIT 20;
```

**Benefits:**
- O(k) complexity vs O(offset + k)
- Handles real-time insertions better
- Efficient for large result sets

---

### Solution 3: Async Processing with Message Queues

**Problem:**
- Bulk notifications block API response
- Database locked for 30+ seconds
- Users experience timeout

**Solution: Async Job Queue**

```
┌────────────┐
│ POST Bulk  │
│Notify (4k) │
└─────┬──────┘
      │
      ▼
┌──────────────────────┐
│ Insert Job Record    │
│ Return JobId (202)   │
│ in ~50ms             │
└─────┬────────────────┘
      │
      ▼
┌──────────────────┐
│ Message Queue    │
│ (RabbitMQ/SQS)   │
└─────┬────────────┘
      │
      ├──> Worker 1 (Process 500 notifications)
      ├──> Worker 2 (Process 500 notifications)
      ├──> Worker 3 (Process 500 notifications)
      └──> Worker 4 (Process 3500 notifications)
           │
           ├──> Batch Insert to DB (100/batch)
           ├──> Publish Redis for real-time (optional)
           ├──> Track progress in Job record
           └──> Send webhook when complete
```

**Code Example:**

```java
@PostMapping("/bulk")
public ResponseEntity<BulkNotificationResponse> createBulkNotification(
        @RequestBody BulkNotificationRequest request) {
    
    // Create job record
    BulkNotificationJob job = bulkJobRepository.save(
        BulkNotificationJob.builder()
            .totalRecipients(request.getRecipientIds().size())
            .jobStatus("QUEUED")
            .createdAt(LocalDateTime.now())
            .build());
    
    // Publish to queue asynchronously
    messagingTemplate.convertAndSend("notifications.bulk", 
        new BulkNotificationMessage(job.getId(), request));
    
    // Return immediately
    return ResponseEntity.status(202).body(
        BulkNotificationResponse.builder()
            .jobId(job.getId())
            .status("QUEUED")
            .totalRecipients(request.getRecipientIds().size())
            .build());
}

// Worker Processing
@RabbitListener(queues = "notifications.bulk")
public void processBulkNotification(BulkNotificationMessage message) {
    BulkNotificationJob job = bulkJobRepository.findById(message.getJobId())
        .orElseThrow();
    
    job.setJobStatus("IN_PROGRESS");
    bulkJobRepository.save(job);
    
    List<Long> recipientIds = message.getRecipientIds();
    int batchSize = 100;
    int successCount = 0;
    int failureCount = 0;
    
    for (int i = 0; i < recipientIds.size(); i += batchSize) {
        List<Long> batch = recipientIds.subList(i, 
            Math.min(i + batchSize, recipientIds.size()));
        
        try {
            // Batch insert
            List<Notification> notifications = batch.stream()
                .map(recipientId -> Notification.builder()
                    .recipientId(recipientId)
                    .type(message.getType())
                    .title(message.getTitle())
                    .content(message.getContent())
                    .createdAt(LocalDateTime.now())
                    .build())
                .toList();
            
            notificationRepository.saveAll(notifications);
            successCount += batch.size();
        } catch (Exception e) {
            failureCount += batch.size();
        }
    }
    
    // Update job status
    job.setJobStatus("COMPLETED");
    job.setSuccessCount(successCount);
    job.setFailureCount(failureCount);
    job.setCompletedAt(LocalDateTime.now());
    bulkJobRepository.save(job);
}
```

**Benefits:**
- Immediate API response (202 Accepted)
- Parallel processing (4-8 workers)
- 4000 notifications in ~2 seconds vs 30 seconds
- Database connections stay available for other queries

**Tradeoffs:**
- Eventual consistency (slight delay)
- Requires message broker infrastructure
- Added operational complexity

---

### Solution 4: Materialized Views for Common Queries

```sql
-- Materialized View: Top Notifications by Type (Last 7 Days)
CREATE MATERIALIZED VIEW mv_top_notifications_7days AS
SELECT 
    recipient_id,
    type,
    COUNT(*) as count,
    MAX(created_at) as latest,
    ARRAY_AGG(id ORDER BY created_at DESC LIMIT 10) as top_ids
FROM notifications
WHERE created_at >= NOW() - INTERVAL '7 days'
    AND deleted_at IS NULL
GROUP BY recipient_id, type;

-- Refresh periodically
REFRESH MATERIALIZED VIEW CONCURRENTLY mv_top_notifications_7days;

-- Query becomes trivial
SELECT top_ids 
FROM mv_top_notifications_7days
WHERE recipient_id = 1042 AND type = 'PLACEMENT';
```

**Benefits:**
- Pre-computed complex aggregations
- Query time: 10ms (vs 500ms)
- Refresh can be scheduled during off-peak

---

### Solution 5: Event-Driven Architecture

**Traditional Request-Response:**
```
Client → API → Database
                  │
                  └─ Sync write
                  └ Blocking
```

**Event-Driven (Preferred):**
```
┌─────────────────┐
│ Notification    │
│ Service         │
└────────┬────────┘
         │
         ├─ Write to DB
         │
         ├─ Publish Event "NotificationCreated"
         │
         ├─> Event: Send Email Service
         ├─> Event: Send Push Service
         ├─> Event: Update Redis Cache
         ├─> Event: Log Metrics
         └─> Event: Webhook to CRM
         
All async, non-blocking
```

**Implementation (Spring Events):**

```java
@Service
public class NotificationService {
    private final ApplicationEventPublisher eventPublisher;
    
    public void createNotification(NotificationRequest request) {
        Notification notification = notificationRepository.save(
            Notification.builder()
                .recipientId(request.getRecipientId())
                .type(request.getType())
                .title(request.getTitle())
                .build());
        
        // Publish event (non-blocking)
        eventPublisher.publishEvent(
            new NotificationCreatedEvent(notification));
    }
}

@Component
public class NotificationEventListeners {
    @EventListener
    public void onNotificationCreated(NotificationCreatedEvent event) {
        // Multiple handlers, each async
        emailService.sendAsync(event.getNotification());
        pushService.sendAsync(event.getNotification());
        analyticsService.trackAsync(event.getNotification());
        cacheService.invalidateAsync(event.getNotification().getRecipientId());
    }
}
```

**Benefits:**
- Loose coupling between services
- Scalable: Add new handlers without modifying core
- Fault tolerance: One service fails, others continue
- Performance: Parallel event processing

---

## Stage 5: Reliable Bulk Notification Flow

### Pseudocode Shortcomings

**Original Pseudocode Issues:**

```java
// PROBLEMATIC CODE
for (Long recipientId : recipientIds) {
    Notification notification = new Notification();
    notification.setRecipientId(recipientId);
    notification.setType(type);
    notificationRepository.save(notification);  // Risk: DB connection fails
}
// Problems:
// 1. No transaction rollback if midway fails
// 2. Duplicate notifications if retry happens
// 3. No dead letter queue for failed notifications
// 4. Memory leak if large list
// 5. No idempotency - resubmitting creates duplicates
// 6. No progress tracking
```

### Improved Reliable Design

```
┌─────────────────────────────────────────────────────────────────┐
│                    BULK NOTIFICATION FLOW                       │
└─────────────────────────────────────────────────────────────────┘

1. VALIDATION & PREPARATION
   ├─ Validate recipient IDs
   ├─ Verify auth permissions
   ├─ Check notification content
   └─ Generate idempotent request ID (UUID)

2. CREATE JOB RECORD (Transactional)
   ├─ INSERT into bulk_notification_jobs
   │  └─ jobId, status="INITIATED", timestamp, idempotentKey
   ├─ Create initial recipient mappings (status="PENDING")
   └─ COMMIT transaction (consistency point 1)

3. QUEUE FOR PROCESSING
   ├─ Publish to message broker (RabbitMQ/Kafka)
   │  ├─ jobId
   │  ├─ recipientIds (batched: 100 per message)
   │  └─ Retry policy: 3 attempts, 5 second backoff
   └─ Return 202 ACCEPTED response immediately

4. WORKER PROCESSING (Multiple Workers)
   ├─ Pull message from queue
   ├─ Check for duplicate processing (idempotentKey in Redis)
   │  └─ If processing, skip
   │  └─ If already processed, return success
   │  └─ If new, mark as "in-processing"
   │
   ├─ FOR EACH BATCH OF 100 RECIPIENTS
   │  │
   │  ├─ BEGIN TRANSACTION
   │  │  │
   │  │  ├─ INSERT notifications (100 records)
   │  │  │  └─ Include idempotentKey in metadata
   │  │  │
   │  │  ├─ Update bulk_notification_recipients
   │  │  │  └─ Set status="SENT", notification_ids
   │  │  │
   │  │  ├─ COMMIT
   │  │  │
   │  │  └─ If COMMIT fails:
   │  │     ├─ ROLLBACK (undo inserts)
   │  │     └─ Send to Dead Letter Queue (DLQ)
   │  │
   │  └─ PUBLISH EVENT (async, non-blocking)
   │     ├─ Send emails (via Email Service)
   │     ├─ Send push notifications
   │     ├─ Update user cache
   │     └─ Track metrics
   │
   └─ After all batches:
      ├─ Update job status="COMPLETED"
      ├─ Calculate success/failure counts
      └─ Mark idempotentKey as "completed"

5. ERROR HANDLING (DLQ Processing)
   ├─ Message received in Dead Letter Queue
   ├─ Log error details
   ├─ Trigger alert/webhook
   ├─ Create incident ticket
   └─ Retry via manual webhook

6. FINAL CONSISTENCY
   ├─ Job completion webhook
   ├─ Update analytics
   ├─ Cleanup old job records (>30 days)
   └─ Send notification to admin dashboard
```

### Implementation Code

```java
@Service
public class BulkNotificationProcessor {
    
    private final NotificationRepository notificationRepository;
    private final BulkJobRepository bulkJobRepository;
    private final RabbitTemplate rabbitTemplate;
    private final RedisTemplate<String, String> redisTemplate;
    private final Logger logger = LoggerFactory.getLogger(this.class);

    private static final String IDEMPOTENCY_PREFIX = "bulk-notify:";
    private static final int BATCH_SIZE = 100;
    private static final int IDEMPOTENCY_TTL = 86400; // 24 hours

    /**
     * Initiates bulk notification job (HTTP endpoint)
     */
    @Transactional
    public ResponseEntity<BulkNotificationResponse> submitBulkNotification(
            BulkNotificationRequest request) {
        
        String idempotentKey = UUID.randomUUID().toString();
        
        // Check for duplicate
        String cached = redisTemplate.opsForValue()
            .get(IDEMPOTENCY_PREFIX + request.getSignature());
        if (cached != null) {
            return ResponseEntity.ok(mapFromCache(cached));
        }

        // Create job record
        BulkNotificationJob job = BulkNotificationJob.builder()
            .idempotentKey(idempotentKey)
            .notificationType(request.getType())
            .totalRecipients(request.getRecipientIds().size())
            .jobStatus("INITIATED")
            .createdAt(LocalDateTime.now())
            .build();
        
        job = bulkJobRepository.save(job);

        // Create recipient mappings
        List<BulkNotificationRecipient> recipients = request.getRecipientIds()
            .stream()
            .map(rid -> BulkNotificationRecipient.builder()
                .jobId(job.getId())
                .recipientId(rid)
                .status("PENDING")
                .build())
            .collect(Collectors.toList());
        
        bulkRecipientRepository.saveAll(recipients);

        // Batch and queue
        List<List<Long>> batches = partition(request.getRecipientIds(), BATCH_SIZE);
        for (List<Long> batch : batches) {
            BulkProcessingMessage message = BulkProcessingMessage.builder()
                .jobId(job.getId())
                .idempotentKey(idempotentKey)
                .recipientIds(batch)
                .type(request.getType())
                .title(request.getTitle())
                .content(request.getContent())
                .build();
            
            rabbitTemplate.convertAndSend("bulk.notifications", message);
        }

        // Cache the request
        redisTemplate.opsForValue().set(
            IDEMPOTENCY_PREFIX + request.getSignature(),
            job.getId().toString(),
            Duration.ofSeconds(IDEMPOTENCY_TTL)
        );

        return ResponseEntity.status(202).body(
            BulkNotificationResponse.builder()
                .jobId(job.getId())
                .status("QUEUED")
                .totalRecipients(request.getRecipientIds().size())
                .createdAt(LocalDateTime.now())
                .build()
        );
    }

    /**
     * Worker process for handling bulk notifications
     */
    @RabbitListener(queues = "bulk.notifications", 
                   ackMode = MANUAL_ACK)
    @Transactional
    public void processBulkNotificationBatch(BulkProcessingMessage message, 
                                            Channel channel, 
                                            @Header(name = "amqp_deliveryTag") 
                                            long deliveryTag) {
        
        String idempotentKey = IDEMPOTENCY_PREFIX + message.getIdempotentKey();
        
        try {
            // Check if already processing or completed
            String status = redisTemplate.opsForValue().get(idempotentKey);
            if ("processing".equals(status)) {
                logger.warn("Duplicate processing detected for job: {}", 
                           message.getJobId());
                channel.basicAck(deliveryTag, false);
                return;
            } else if ("completed".equals(status)) {
                logger.info("Job already completed: {}", message.getJobId());
                channel.basicAck(deliveryTag, false);
                return;
            }

            // Mark as processing
            redisTemplate.opsForValue().setIfAbsent(idempotentKey, "processing",
                Duration.ofHours(1));

            // Create notifications
            List<Notification> notifications = createNotificationBatch(
                message.getRecipientIds(),
                message.getType(),
                message.getTitle(),
                message.getContent()
            );

            // Save atomically
            List<Notification> saved = notificationRepository.saveAll(notifications);

            // Update recipient status
            updateRecipientStatus(message.getJobId(), 
                                 message.getRecipientIds(), 
                                 "SENT",
                                 saved);

            // Publish async events
            publishNotificationEvents(saved);

            // Mark complete and ack
            redisTemplate.opsForValue().set(idempotentKey, "completed",
                Duration.ofDays(1));
            channel.basicAck(deliveryTag, false);
            
            logger.info("Successfully processed batch for job: {}", 
                       message.getJobId());

        } catch (DataAccessException e) {
            logger.error("Database error processing batch", e);
            
            // Send to Dead Letter Queue
            try {
                rabbitTemplate.convertAndSend("bulk.notifications.dlq", message);
                channel.basicAck(deliveryTag, false);
            } catch (Exception ex) {
                logger.error("Failed to send to DLQ", ex);
                try {
                    channel.basicNack(deliveryTag, false, true); // Requeue
                } catch (IOException ioe) {
                    logger.error("Failed to nack message", ioe);
                }
            }
        } catch (Exception e) {
            logger.error("Unexpected error processing batch", e);
            try {
                channel.basicNack(deliveryTag, false, true); // Requeue
            } catch (IOException ex) {
                logger.error("Failed to nack message", ex);
            }
        }
    }

    /**
     * Handle Dead Letter Queue (failed notifications)
     */
    @RabbitListener(queues = "bulk.notifications.dlq")
    public void processDlq(BulkProcessingMessage message) {
        logger.error("Processing DLQ message for job: {}", message.getJobId());
        
        // Log for manual review
        BulkNotificationJob job = bulkJobRepository.findById(message.getJobId())
            .orElse(null);
        if (job != null) {
            job.setJobStatus("FAILED");
            job.setCompletedAt(LocalDateTime.now());
            bulkJobRepository.save(job);
        }
        
        // Send alert
        alertService.notifyAdminDlqFailure(message.getJobId(), message);
    }

    private List<Notification> createNotificationBatch(List<Long> recipientIds,
                                                       String type,
                                                       String title,
                                                       String content) {
        return recipientIds.stream()
            .map(rid -> Notification.builder()
                .recipientId(rid)
                .type(type)
                .title(title)
                .content(content)
                .isRead(false)
                .createdAt(LocalDateTime.now())
                .build())
            .collect(Collectors.toList());
    }

    private void publishNotificationEvents(List<Notification> notifications) {
        notifications.forEach(n -> 
            eventPublisher.publishEvent(new NotificationCreatedEvent(n))
        );
    }

    private <T> List<List<T>> partition(List<T> list, int size) {
        return IntStream.range(0, (list.size() + size - 1) / size)
            .mapToObj(i -> list.subList(i * size, 
                Math.min(i * size + size, list.size())))
            .collect(Collectors.toList());
    }
}
```

### Tradeoffs

| Approach | Pros | Cons |
|----------|------|------|
| **Synchronous** | Simple, immediate consistency | Blocks API, slow response, risk of failures |
| **Async with Queue** | Fast response, fault-tolerant | Eventual consistency, extra infrastructure |
| **Transactional Outbox** | Best consistency guarantees | Most complex, slower |
| **Event-Driven** | Scalable, decoupled | Requires careful event design |

**RECOMMENDATION**: Async with Queue + Transactional Outbox pattern for critical financial notifications.

---

## Stage 6: Priority Inbox Implementation

### Algorithm: Min-Heap for Top-10 Notifications

**Problem Statement:**
- User has 500+ unread notifications
- Need TOP 10 by priority
- Priority = Type hierarchy + Recency

**Naive Approach (SLOW):**
```sql
SELECT * FROM notifications 
WHERE recipient_id = 1042 AND is_read = false
ORDER BY type_priority DESC, created_at DESC
LIMIT 10;
-- Cost: O(n log n) - sorts all 500 notifications
```

**Optimal Approach (Min-Heap in Memory):**
```
TIME COMPLEXITY: O(n * log k) where n = 500, k = 10
SPACE COMPLEXITY: O(k) = O(10) = constant
```

### Implementation

```java
/**
 * Min-Heap based Top-K notification extraction.
 * 
 * Algorithm Explanation:
 * 1. Maintain a min-heap of size K with highest scoring items
 * 2. For each new item:
 *    - If heap size < K: Add item
 *    - Else if item.score > min_item.score: Remove min, add new item
 * 3. Time: O(n * log k) - Far better than O(n log n)
 * 4. Space: O(k) - Constant space for top K items
 */
@Service
public class PriorityNotificationService {
    
    public TopPriorityNotificationsResponseDTO getTopPriorityNotifications(
            Long recipientId) {
        
        // Fetch all unread notifications
        List<NotificationDTO> unreadNotifications = 
            notificationClient.fetchUnreadNotificationsByRecipient(recipientId);
        
        // Convert to priority notifications
        List<PriorityNotificationDTO> priorityNotifications = 
            unreadNotifications.stream()
                .map(this::toPriorityNotification)
                .collect(Collectors.toList());
        
        // Extract top 10 using min-heap
        List<PriorityNotificationDTO> top10 = extractTop10(priorityNotifications);
        
        // Sort by priority descending
        top10.sort((n1, n2) -> 
            Integer.compare(n2.getPriorityScore(), n1.getPriorityScore()));
        
        return TopPriorityNotificationsResponseDTO.builder()
            .topNotifications(top10)
            .totalUnreadCount(unreadNotifications.size())
            .returnedCount(top10.size())
            .algorithmComplexity("Min-Heap Top-K: O(n*log(k)) where n=notifications, k=10")
            .build();
    }
    
    /**
     * Extracts top K notifications using min-heap algorithm.
     * More efficient than sorting all notifications.
     * 
     * @param notifications all unread notifications
     * @return top 10 notifications
     */
    private List<PriorityNotificationDTO> extractTop10(
            List<PriorityNotificationDTO> notifications) {
        
        if (notifications.isEmpty()) {
            return new ArrayList<>();
        }
        
        final int K = 10;
        
        // Min-heap: Min priority score at root (lowest priority in top 10)
        PriorityQueue<PriorityNotificationDTO> minHeap = 
            new PriorityQueue<>(Comparator.comparingInt(
                PriorityNotificationDTO::getPriorityScore));
        
        // Maintain heap of size K with highest scores
        for (PriorityNotificationDTO notification : notifications) {
            if (minHeap.size() < K) {
                // Heap not full, add item
                minHeap.offer(notification);
            } else if (notification.getPriorityScore() > minHeap.peek().getPriorityScore()) {
                // New item has higher priority than minimum in heap
                // Remove minimum and add new item
                minHeap.poll();
                minHeap.offer(notification);
            }
            // Else: item priority < min in heap, skip
        }
        
        // Extract from heap into list
        return new ArrayList<>(minHeap);
    }
    
    /**
     * Converts notification to priority notification with scored priority.
     * 
     * Priority Score Formula:
     * score = (typePriority * 1,000,000) + recencyBonus
     * 
     * Examples:
     * - PLACEMENT 1 hour ago: (3 * 1,000,000) + 999,500 = 3,999,500
     * - RESULT 2 hours ago: (2 * 1,000,000) + 999,000 = 2,999,000
     * - EVENT 3 hours ago: (1 * 1,000,000) + 998,000 = 1,998,000
     */
    private PriorityNotificationDTO toPriorityNotification(
            NotificationDTO notification) {
        
        NotificationType type = NotificationType.fromValue(notification.getType());
        int typePriority = type.getPriority(); // 3, 2, or 1
        
        long createdEpoch = parseTimestampToEpoch(notification.getCreatedAt());
        int recencyBonus = calculateRecencyBonus(createdEpoch);
        
        int priorityScore = (typePriority * 1_000_000) + recencyBonus;
        
        return PriorityNotificationDTO.builder()
            .id(notification.getId())
            .type(notification.getType())
            .title(notification.getTitle())
            .content(notification.getContent())
            .isRead(notification.getIsRead())
            .createdAt(notification.getCreatedAt())
            .priorityScore(priorityScore)
            .typePriority(typePriority)
            .createdAtEpoch(createdEpoch)
            .build();
    }
    
    private int calculateRecencyBonus(long createdEpoch) {
        long now = System.currentTimeMillis() / 1000;
        long ageSeconds = now - createdEpoch;
        
        // Linear decay: Newest = 999,999, Oldest (30 days) = 0
        long maxAge = 30 * 24 * 60 * 60; // 30 days in seconds
        long bonus = Math.max(0, 999_999 - (ageSeconds * 999_999 / maxAge));
        
        return (int) Math.min(bonus, 999_999);
    }
}
```

### Algorithm Visualization

**Heap Evolution (Processing 15 Notifications):**

```
Initial: Heap is empty

Process Notif 1 (PLACEMENT, score 3000): 
  Heap: [3000]

Process Notif 2 (RESULT, score 2000):
  Heap: [2000, 3000]

Process Notif 3 (EVENT, score 1000):
  Heap: [1000, 3000, 2000]

Process Notif 4 (PLACEMENT, score 3500):
  Heap: [1000, 3000, 2000, 3500]  → More efficient than sorting

... (continue until heap size = 10)

Final Heap (size 10):
  Min(root): 1200
  [1200, 1500, 1800, 2100, 2400, 2700, 3000, 3200, 3500, 3800]

Extract to List & Sort Descending:
  [3800, 3500, 3200, 3000, 2700, 2400, 2100, 1800, 1500, 1200]
  └─ These are TOP 10 notifications
```

### Performance Comparison

| Operation | Naive Sort | Min-Heap |
|-----------|-----------|----------|
| **500 notifications** | O(500 log 500) = 4,500 ops | O(500 log 10) = 2,500 ops |
| **Time** | ~50ms | ~25ms |
| **Memory** | O(500) = 500 items | O(10) = 10 items |
| **10,000 notifications** | O(10k log 10k) = 130k ops | O(10k log 10) = 33k ops |
| **Time** | ~500ms | ~125ms | 4x faster |

---

### Screenshots Instructions

**Desktop View:**
```
┌─────────────────────────────────────────────────────────┐
│  AffordMed Notifications    [Bell Icon]     [Settings]  │
├─────────────────────────────────────────────────────────┤
│                                                           │
│  ⭐ TOP PRIORITY NOTIFICATIONS (10/500 unread)          │
│                                                           │
│  🟡 [PLACEMENT] Offer from TechCorp                     │
│     "Congratulations! Interview pending..."             │
│     10 min ago                                           │
│                                                           │
│  🟠 [RESULT] Exam Results - DSA Final                   │
│     "Your score: 87/100 - Excellent"                    │
│     2 hours ago                                          │
│                                                           │
│  🟢 [EVENT] Campus Recruitment Drive 2026               │
│     "Internship fair next week on Campus"               │
│     Yesterday                                            │
│                                                           │
│  [View All Notifications]  [Settings]  [Mark All Read]  │
└─────────────────────────────────────────────────────────┘

Mobile View:
┌─────────────────┐
│  Notifications  │
├─────────────────┤
│                 │
│ 🔴 10 Unread   │
│                 │
│ [PLACEMENT]    │
│ TechCorp       │
│ 10 min        │
│ ─────────────  │
│                 │
│ [RESULT]       │
│ DSA Final      │
│ 2 hours       │
│ ─────────────  │
│                 │
│ [VIEW ALL]    │
│ 497 MORE      │
│                 │
└─────────────────┘
```

---

## API Response Examples

### Example 1: Top Priority Notifications Response

```json
{
  "status": "success",
  "message": "Top priority notifications retrieved successfully",
  "recipientId": 1042,
  "topNotifications": [
    {
      "id": 1042,
      "type": "PLACEMENT",
      "title": "Placement Offer from TechCorp",
      "content": "Congratulations! You have been selected for the placement drive. Interview scheduled for June 15, 2026.",
      "isRead": false,
      "createdAt": "2026-05-30T10:30:00Z",
      "priorityScore": 3000845,
      "typePriority": 3,
      "recipientId": 1042
    },
    {
      "id": 1041,
      "type": "RESULT",
      "title": "DSA Final Exam Results",
      "content": "Your exam results have been published. You scored 87/100.",
      "isRead": false,
      "createdAt": "2026-05-30T08:15:00Z",
      "priorityScore": 2000823,
      "typePriority": 2,
      "recipientId": 1042
    },
    {
      "id": 1040,
      "type": "EVENT",
      "title": "Campus Recruitment Drive 2026",
      "content": "Internship fair on campus next week. Register now!",
      "isRead": false,
      "createdAt": "2026-05-29T14:00:00Z",
      "priorityScore": 1000600,
      "typePriority": 1,
      "recipientId": 1042
    }
  ],
  "totalUnreadCount": 500,
  "returnedCount": 3,
  "algorithmComplexity": "Min-Heap based Top-K Selection - O(n*log(k)) where n=500 notifications, k=10",
  "executionTimestamp": "2026-05-30T12:00:00Z"
}
```

### Example 2: Bulk Notification Job Status

```json
{
  "status": "success",
  "jobId": "bulk-job-550e8400-e29b-41d4-a716-446655440000",
  "totalRecipients": 4000,
  "successCount": 4000,
  "failureCount": 0,
  "jobStatus": "COMPLETED",
  "createdAt": "2026-05-30T11:30:00Z",
  "completedAt": "2026-05-30T11:35:15Z",
  "message": "Bulk notification job completed successfully"
}
```

---

## Summary Table

| Component | Technology | Complexity | Performance |
|-----------|-----------|-----------|------------|
| API Design | REST with pagination | Medium | 100-500ms |
| Storage | PostgreSQL | Medium | < 50ms with indexes |
| Query Opt | Indexes + Partitioning | Medium | 10-50ms |
| Performance | Redis + Async + Events | High | 10-100ms |
| Bulk Flow | Queue + DLQ + Transactional | High | 2-5s for 4k |
| Priority | Min-Heap Algorithm | Medium | 10-50ms for 500 notif |

---

**Document Complete**
