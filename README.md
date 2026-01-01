# StreamScale 🚀

**StreamScale** is a high-concurrency e-commerce engine designed to handle massive traffic spikes using an **Event-Driven Microservices Architecture**. Unlike traditional monolithic apps, StreamScale decouples order reception from inventory processing, ensuring zero data loss and high availability.

## 🏗 Architecture
The system implements the **Saga Pattern (Orchestration)** to manage distributed transactions across services.

* **Order Service:** Accepts high-throughput write requests and publishes events to Kafka.
* **Inventory Service:** Consumes events, manages atomic stock locking, and triggers compensation events (Rollbacks) if stock is unavailable.
* **Apache Kafka:** Acts as the asynchronous message broker ensuring "At-Least-Once" delivery.
* **Frontend:** A Real-time React dashboard that polls for eventual consistency updates.

## 🛠 Tech Stack
* **Backend:** Java 17, Spring Boot 3, Spring Cloud
* **Messaging:** Apache Kafka, Zookeeper
* **Database:** PostgreSQL (Cloud/Local), Spring Data JPA
* **Frontend:** React.js, Tailwind CSS, Vite
* **Infrastructure:** Docker, Docker Compose

## 🚀 How to Run Locally

### 1. Start Infrastructure
```bash
docker-compose up -d
```

### 2. Start Microservices

```bash
# Terminal 1
cd order-service && mvn spring-boot:run

# Terminal 2
cd inventory-service && mvn spring-boot:run
```

### 3. Start Frontend
```bash
cd streamscale-ui && npm run dev
```