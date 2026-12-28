# Spring Microservices Architecture - Java / Spring Boot

Four Java 17 / Spring Boot 3.4.2 applications: Product Service, Order Service, Netflix Eureka (Discovery Server) and Spring Cloud Config (Config Server).

Product owns its PostgreSQL 17 database and Flyway migrations. Order queries Product using OpenFeign and Eureka, without a fixed Product URL. Both business services use MapStruct 1.6.3. The application configuration uses YAML exclusively. Product and Order import shared and service-specific settings from Config Server, which reads a read-only mounted configuration repository (native filesystem backend). Credentials remain in Docker environment variables.

## Local Docker environment

Docker Desktop with Compose 2.36+ is required. No Windows Java, Maven, or PostgreSQL is needed. The Dockerfiles compile and package the applications inside Maven/JDK build containers and run the resulting JARs as non-root users in Java runtime containers.

PostgreSQL is not published to the host. A named volume persists development data. The Product service is connected to the isolated database network and shared service network, and it advertises only the shared service-network IP to Eureka.

To locate the Docker CLI and its credential helper in the current Windows PowerShell session:

```powershell
cd C:\workspace\spring-microservices-architecture
$dockerBin = "$env:USERPROFILE\AppData\Local\Programs\DockerDesktop\resources\bin"
if (Test-Path "$dockerBin\docker.exe") { $env:Path = "$dockerBin;$env:Path" }
docker version
```

## Manual verification (isolated from other projects)

Use an independent Compose project name and dedicated ports to avoid touching the development stack or other systems. Keep these commands in the same PowerShell session.

```powershell
$project = "microservices-check-" + (Get-Date -Format yyyyMMddHHmmss)
$env:PRODUCT_DB_PASSWORD = [Guid]::NewGuid().ToString('N')
$env:ORDER_HTTP_PORT = '18882'
$env:EUREKA_HTTP_PORT = '18761'
$env:CONFIG_HTTP_PORT = '18888'
$env:NGINX_HTTP_PORT = '18080'

docker compose -p $project config --quiet
docker compose -p $project build --no-cache
docker compose -p $project up -d --no-build
docker compose -p $project ps
```

1. Open the Eureka dashboard at http://localhost:18761. Wait for PRODUCT-SERVICE and ORDER-SERVICE to show UP.
2. View the registry and instance addresses through http://localhost:18761/eureka/apps.
3. Check Product API at http://localhost:18080/products and http://localhost:18080/products/1.
4. Check Order API at http://localhost:18882/orders/preview?productId=1. On a fresh database, it returns the sample keyboard and price 150.00.
5. Verify the actual database and Flyway history:

```powershell
docker compose -p $project exec product-db psql -U product_app -d product_db -c "SELECT * FROM products;"
docker compose -p $project exec product-db psql -U product_app -d product_db -c "SELECT version, description, success FROM flyway_schema_history;"
docker compose -p $project exec product-db psql -U product_app -d product_db -c "UPDATE products SET price = 175.25 WHERE sku = 'KEYBOARD-001';"
```

Refresh both API endpoints. The price must be 175.25 in Product and Order.

6. Stop Product, wait for its deregistration and verify Order. The basic Order endpoint should remain available and preview should return HTTP 503.

```powershell
docker compose -p $project stop product-service
curl.exe -i "http://localhost:18882/orders"
curl.exe -i "http://localhost:18882/orders/preview?productId=1"
```

7. Recreate Product and wait for registration and cache convergence. Order is not recreated:

```powershell
docker compose -p $project up -d --no-deps --no-build --force-recreate product-service
curl.exe -i "http://localhost:18882/orders/preview?productId=1"
```

The price must still be 175.25. Inspect the Eureka registry for the advertised IP. Discovery/registry caches are eventually consistent; wait and retry if needed. The shared config-repository/application.yml uses a 5-second heartbeat, a 20-second lease and a 5-second registry eviction interval, with Eureka self-preservation disabled for this development environment to remove stale entries faster. Business services require no Spring profile; Config Server uses the built-in native backend. Before production deployment, review lease settings and enable self-preservation. Product also loads the demo data migrations by default. A container marked Started does not guarantee that Spring Boot is ready; inspect compose logs and the HTTP endpoint before recreating it again.

Review logs:

```powershell
docker compose -p $project logs config-server discovery-server product-service order-service product-db
```

When finished, remove only the uniquely named verification project's containers, networks, database volume and project images:

```powershell
docker compose -p $project down --volumes --rmi local
```

The separate development stack is unaffected. The project contains no automated test source or verification script; these are manual integration checks.

## Lesson 05 - Spring Cloud Config

The config-server runs on port 8888 and reads config-repository/ through a read-only bind mount. Its built-in native profile selects the filesystem backend, not an environment-specific profile. The Config Server is independent from Eureka; clients use Docker DNS (http://config-server:8888) and mandatory spring.config.import. Compose waits for the Config Server HTTP health check before starting Product and Order.

When continuing an existing verification project, keep its original project name, database password, and host port variables. Do not reset PostgreSQL or its volume.

```powershell
docker compose -p $project up -d --build
docker compose -p $project ps
docker compose -p $project port config-server 8888
docker compose -p $project port discovery-server 8761
docker compose -p $project port nginx 80
docker compose -p $project port order-service 8082
```

Use the host ports printed above. With the default ports:

```powershell
curl.exe -i "http://localhost:8888/product-service/default"
curl.exe -i "http://localhost:8888/order-service/default"
curl.exe -i "http://localhost:8080/products/1"
curl.exe -i "http://localhost:8082/orders/preview?productId=1"
curl.exe -i -H "Accept: application/json" "http://localhost:8761/eureka/apps/ORDER-SERVICE"
docker compose -p $project exec product-db psql -U product_app -d product_db -c "SELECT * FROM products;"
```

The Config Server responses must contain both shared and service-specific YAML property sources, with no database credentials. The registry should show both business services UP, and the APIs should return matching product prices from PostgreSQL. Allow time for startup and registry cache convergence.

To prove configuration externalization, inspect the Order Service Eureka metadata (config-version: v1), edit config-repository/order-service.yml to change that property to v2, then restart only Order without building its image:

```powershell
docker compose -p $project restart order-service
```

Wait for registration and query the registry again. The new metadata must be v2 and Order must still return product data. Revert the value to v1 and restart Order again if desired. Editing the mounted files does not, by itself, refresh an already-running client; the restart loads the new configuration.

## Lesson 06.1 - NGINX as a web server (Windows and Linux)

NGINX runs in a Linux Alpine container on both Windows (Docker Desktop) and Linux (Docker Engine). Its configuration and static HTML are mounted read-only from nginx/default.conf and nginx/html/. It listens on port 80 in the container and port 8080 on the host by default (override NGINX_HTTP_PORT to avoid port conflicts). Only loopback access is published. The existing Java applications, Eureka, PostgreSQL and Config Server remain unchanged.

Continue with the existing project and database environment variables:

```powershell
docker compose -p $project up -d nginx
docker compose -p $project exec nginx nginx -t
docker compose -p $project exec nginx uname -s
docker compose -p $project port nginx 80
curl.exe -i http://localhost:8080/
curl.exe -i http://localhost:8080/inexistente
docker compose -p $project logs --tail 30 nginx
```

Use the host port reported by Compose if it differs from 8080. Expect Linux, successful configuration validation, HTTP 200 for the static home page, and HTTP 404 for the missing route. The commands work on Linux too (use curl instead of curl.exe and set the project variable in Bash).

After editing default.conf, validate before reloading:

```powershell
docker compose -p $project exec nginx nginx -t
docker compose -p $project exec nginx nginx -s reload
```

This step serves static HTML only. Reverse proxying, load balancing and API gateway routing come in later lessons; TLS, SSH and custom DNS configuration are out of scope.

## Lesson 06.2 - HTTP routing and request logs

The NGINX default.conf is loaded inside the http context. It defines two exact-match paths, /architecture (serves the existing index.html) and /nginx-health (returns HTTP 200 with NGINX OK). The fallback location / continues to serve static files and return HTTP 404 for missing resources. This health route checks NGINX only, not the Java applications or database.

The custom access log records client address, request, HTTP status and request duration in seconds. Access logs go to stdout and error logs (warning and above) to stderr; Docker captures both.

Validate and reload only NGINX in the existing project:

```powershell
docker compose -p $project exec nginx nginx -t
docker compose -p $project exec nginx nginx -s reload
curl.exe -i http://localhost:8080/
curl.exe -i http://localhost:8080/architecture
curl.exe -i http://localhost:8080/nginx-health
curl.exe -i http://localhost:8080/inexistente
docker compose -p $project logs --tail 20 nginx
```

Expected HTTP statuses: 200, 200, 200 and 404 respectively. Use the host port from docker compose port nginx 80 if different. No image rebuild or Java restart is needed. Reverse proxy and load balancing have not been configured yet.

## Lesson 06.3 - Reverse proxy

NGINX now forwards /products (and its subpaths) to product-service:8081, and /orders (and its subpaths) to order-service:8082. It preserves request paths and query strings, adds forwarded headers, continues serving the static architecture diagram, and logs the upstream address and response status.

The existing Order-to-Product OpenFeign/Eureka communication and PostgreSQL integration are unchanged. Since lesson 06.4, Product has no published host port; use NGINX for external Product calls. Compose starts the application containers before NGINX; container startup does not guarantee HTTP readiness. If a backend container is recreated with a new IP, validate and reload NGINX to resolve the service name again.

```powershell
docker compose -p $project exec nginx nginx -t
docker compose -p $project exec nginx nginx -s reload
curl.exe -i "http://localhost:8080/products"
curl.exe -i "http://localhost:8080/products/1"
curl.exe -i "http://localhost:8080/orders"
curl.exe -i "http://localhost:8080/orders/preview?productId=1"
curl.exe -i "http://localhost:8080/inexistente"
docker compose -p $project logs --tail 20 nginx
docker compose -p $project exec product-db psql -U product_app -d product_db -c "SELECT * FROM products;"
```

Expect HTTP 200 for the valid API calls, HTTP 404 for an unknown static route, successful upstream status in NGINX logs, and product data consistent with PostgreSQL. No Java rebuild is required.

## Lesson 06.4 - Load balancing

NGINX routes Product API requests to the upstream group product_backend. The Docker service name resolves to the available Product container addresses when NGINX loads its configuration. The default algorithm is Round Robin. Product exposes its internal port 8081 without publishing a fixed host port, so replicas can share the same container port. All replicas use the same PostgreSQL database. Order still calls Product using OpenFeign and Eureka.

Keep the original project name and PRODUCT_DB_PASSWORD when restarting an existing stack. Do not delete the database volume.

```powershell
docker compose -p $project down
docker compose -p $project up -d --build --scale product-service=3
docker compose -p $project ps
docker compose -p $project exec nginx nginx -t
docker compose -p $project exec nginx nginx -s reload
1..9 | ForEach-Object { curl.exe -sS -o NUL -w "%{http_code}\n" "http://localhost:8080/products/1" }
docker compose -p $project logs --tail 20 nginx
```

Wait for three Product instances to show UP in Eureka before exercising the routes. Verify three distinct upstream IPs and HTTP 200 in the access logs. After changing the number of replicas or recreating them with different IPs, validate and reload NGINX to refresh the upstream addresses. Check the Product and Order endpoints and query PostgreSQL as in the previous lesson. The static architecture diagram depicts the target scale, not a live status dashboard.

## Normal development startup

Copy .env.example to .env once, set your own local password and optional host ports, then execute:

```powershell
docker compose up --build -d
docker compose ps
docker compose down
```

Default URLs: NGINX http://localhost:8080, Config Server http://localhost:8888, Eureka http://localhost:8761, Product http://localhost:8080/products, Order http://localhost:8082/orders/preview?productId=1. Do not use down --volumes for the development stack unless you deliberately want to delete its local data.

## Lesson 07.1 - Fault boundaries and request validation

Product and Order now use Jakarta Bean Validation for input parameters. Their API exception handlers return Problem Details with a stable error code and a list of field violations for invalid requests. Order translates OpenFeign integration failures into application exceptions before mapping them to HTTP responses.

After rebuilding both business services in Docker and waiting for them to register with Eureka, verify:

| Request | Expected HTTP status | Error code |
| --- | --- | --- |
| GET /products/1 | 200 | - |
| GET /products/0 | 400 | VALIDATION_FAILED |
| GET /products?page=-1&size=101 | 400 | VALIDATION_FAILED |
| GET /products/999999 (if absent) | 404 | PRODUCT_NOT_FOUND |
| GET /orders/preview?productId=0 | 400 | VALIDATION_FAILED |
| GET /orders/preview (missing parameter) | 400 | VALIDATION_FAILED |
| GET /orders/preview?productId=1 | 200 | - |

Stop all Product replicas, allow the discovery registry to converge, and repeat the Order preview. Expect HTTP 503 with SERVICE_UNAVAILABLE. The independent GET /orders endpoint should still return 200. Restore the Product replicas and verify successful requests again. No resilience library has been added yet.
## Version management

Spring Cloud BOM 2024.0.0 manages Config, Eureka, Feign and LoadBalancer for the current Spring Boot 3.4 generation. Upgrade to a supported compatible release train before publishing the final portfolio.
