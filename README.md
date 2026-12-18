# Home Repair Service Hub: Lab 02

Spring Boot REST API with two persisted modules, **CustomerProfile** and **RepairRequest** (called "listings" in the API),
built with controllers, services, DTOs and Spring Data JPA repositories.

- Base package: `edu.sst.homerepairservicehub`
- Entry point: `HomeRepairServiceHubApplication`
- Java 17+, Spring Boot 3.5, Maven
- Database: file-based H2 by default (records survive restarts); PostgreSQL via a profile

## Setup

### Run with the default database (H2, file-based)

```bash
mvn spring-boot:run
```

The API is at `http://localhost:8080`. Data is stored in `./data/homerepair.mv.db`, so it persists across restarts.
Delete the `data/` folder to start clean.

### Run against PostgreSQL

```bash
docker run --name hrsh-pg -e POSTGRES_DB=homerepair -e POSTGRES_USER=homerepair \
  -e POSTGRES_PASSWORD=homerepair -p 5432:5432 -d postgres:16

mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Override connection details with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

### Run the tests

```bash
mvn test
```

Tests use an in-memory H2 database (profile `test`) and exercise the real HTTP layer with MockMvc.

### Build a jar

```bash
mvn clean package
java -jar target/home-repair-service-hub-0.0.1-SNAPSHOT.jar
```

## Project layout

```
edu.sst.homerepairservicehub
├── HomeRepairServiceHubApplication
├── controller   CustomerProfileController, RepairRequestController
├── service      CustomerProfileService, RepairRequestService
├── repository   CustomerProfileRepository, RepairRequestRepository
├── entity       CustomerProfile, RepairRequest
├── dto          <Entity>CreateRequest / ReplaceRequest / PatchRequest / Response
├── exception    ResourceNotFoundException (404), DuplicateEmailException (409), InvalidRequestException (400)
└── util         TagUtils
```

## Endpoints

| Method | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 + `Location` |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=` | `searchByTag` | 200 |
| POST | `/api/listings` | `create` | 201 + `Location` |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

Errors: **400** invalid input, **404** missing record or owner, **409** duplicate contact email.
Searches and lists with no matches return `[]` with status 200.

### Examples (the lab's sample)

```bash
# 1. Create Sam Patel
curl -i -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' -d '{
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "areaTags": ["north-district"]
}'
# -> 201 {"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","areaTags":["north-district"]}

# 2. Create the listing under that profile
curl -i -X POST localhost:8080/api/listings -H 'Content-Type: application/json' -d '{
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "categoryTags": ["plumbing"],
  "ownerId": 1
}'
# -> 201 {"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","categoryTags":["plumbing"],"ownerId":1}

# 3. Find each record by tag (case-insensitive, complete tag)
curl 'localhost:8080/api/profiles/search?tag=North-District'
curl 'localhost:8080/api/listings/search?tag=PLUMBING'

# 4. Retrieve the listing through its owner
curl localhost:8080/api/listings/by-owner/1

# PATCH: change one field, everything else is preserved
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' \
  -d '{"description":"Customer in East District"}'
```

A Postman collection is in `postman/home-repair-service-hub.postman_collection.json`
(import it, start the app, run the folders in order; each request has a status assertion).

## DTO and design decisions

- **Separate DTOs per operation** (`CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response`) as Java records.
  Entities never leave the service layer; the service does all mapping.
- **Listing response exposes `ownerId`**, not the owner entity.
- **Validation** uses Jakarta Bean Validation on the request DTOs; failures return 400.
- **PUT** supplies the full editable state: all fields are required (tag lists may be empty but not null).
- **PATCH** changes only supplied fields.
  - **Explicit `null` is treated exactly like an omitted field: the stored value is left unchanged.**
    A field cannot be cleared by sending `null`.
  - A supplied value must still be valid (not blank, well-formed email).
  - An empty tag array (`[]`) clears the tags. `{}` is a valid no-op patch.
- **Ownership**: `ownerId` is accepted on create, PUT and PATCH for listings and must refer to an existing profile (404 otherwise).
- **Tags** are stored trimmed and lower-cased with duplicates removed, and returned sorted.
  Search matches a complete tag, ignoring case, and returns each record once (`select distinct` with bound `:tag` parameter).
- **Emails** are stored trimmed and lower-cased, so the unique constraint is effectively case-insensitive.
  The service also checks `findByEmailIgnoreCase` first and maps a unique-constraint race to 409.
- **Relationship**: `RepairRequest.owner` is `@ManyToOne(optional = false)`; `CustomerProfile.listings` is the inverse `@OneToMany`.
  The field is named `owner`, so the derived method `findByOwner_Id` works as required.
- **Lists are ordered by id** for stable output. `findByOwnerId` checks the profile exists before loading listings.
- No authentication, pagination or global error handler (out of scope for Lab 02); statuses come from `@ResponseStatus`
  exceptions and Spring's defaults.

## Verification checklist

The automated tests in `src/test/java/.../HomeRepairServiceHubApiTests.java` cover the items below.
Run `mvn test`, then record your results here before submitting.

| Check | Covered by | Expected | Result |
|---|---|---|---|
| Create / list / retrieve / replace / patch / search, both modules | `createReturns201...`, `putReplaces...`, `listingPutAndPatch`, `sampleWalkthrough` | 201 / 200 | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `POST`/`GET`/search returned `201` / `200` |
| GET responses contain DTO fields only | `createReturns201...`, `listingResponseExposesOwnerId...` | no `listings` / `owner` field | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `GET` returned DTO fields (`ownerId`, no `listings`/`owner`) |
| PATCH one field preserves the rest | `patchChangesOnlySuppliedFields...` | other fields unchanged | Passed (`mvn clean test`: 22/22 tests passed); unsupplied fields remained unchanged |
| Explicit null on PATCH | `patchTreatsExplicitNullAsUnchanged` | field unchanged | Passed (`mvn clean test`: 22/22 tests passed); explicit `null` left stored fields unchanged |
| Mixed-case tag search | `tagSearchIsCaseInsensitive...` | match found, partial tag does not match | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `tag=North-District` & `tag=PLUMBING` returned `200` match, `tag=plumb` returned `200 []` |
| No results | `searchWithNoMatchesReturnsEmptyArray` | `[]` | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `tag=nowhere` & `tag=nothing` returned `200 []` |
| Invalid input | `invalid*Is400` | 400 | Passed (`mvn clean test`: 22/22 tests passed); live `curl` invalid `POST` payloads, blank `tag`, and `/api/profiles/abc` returned `400` |
| Missing record | `missingRecordsAre404`, `listingForUnknownOwnerIs404` | 404 | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `/api/profiles/9999`, `/api/listings/9999`, and unknown `ownerId: 9999` returned `404` |
| Duplicate email | `duplicateEmailIs409` | 409 | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `POST` with `SAM@example.test` returned `409` |
| Existing vs unknown owner | `byOwner*` tests | 200 (maybe `[]`) / 404 | Passed (`mvn clean test`: 22/22 tests passed); live `curl` `/by-owner/1` returned `200` `[listing]`, `/by-owner/33` returned `200 []`, `/by-owner/9999` returned `404` |
| Records survive a restart | manual | see below | Passed: created Sam Patel (`id=1`) & Leaking kitchen tap (`id=1`), stopped and restarted `mvn spring-boot:run`; `GET /api/profiles` & `GET /api/listings/by-owner/1` returned both (`200`) |

**Restart check (manual):** start the app, create the sample profile and listing, stop it (Ctrl+C), start it again,
then `GET /api/profiles` and `GET /api/listings/by-owner/1`. Both records should still be returned.

## Submission checklist

1. Push the code and this README to your GitHub repository and give the instructor access.
2. In the Lab 02 form enter your full name, SST email and SST roll number exactly as in SST records.
3. Provide the repository URL and the **full** commit hash (`git rev-parse HEAD`) of the commit to grade, and confirm it is pushed.
