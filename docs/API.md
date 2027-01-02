# API reference

The API manages **seller profiles** and the **listings** that belong to them. The local base URL is `http://localhost:8080`. Requests and responses use JSON.

With the API running, you can also use:

- Swagger UI: `/swagger-ui.html`
- OpenAPI document: `/v3/api-docs` (JSON) or `/v3/api-docs.yaml`

## Authentication

By default, every `/api/**` request except `/api/health` needs a Firebase ID token:

```http
Authorization: Bearer <Firebase ID token>
```

A missing, invalid or expired token returns `401` with an empty body. `/api/health`, `/actuator/health`, Swagger UI and the OpenAPI document are public.

When the backend runs with `MARKETPLACE_AUTH_ENABLED=false`, no token is needed.

### Ownership

A seller profile belongs to the user who creates it. Any signed-in user can read profiles and listings, but only the owner can:

- change the profile
- add listings to it, or change its listings
- move a listing to another profile, which they must also own

Other users get `403`. Profiles with no owner, such as those created while authentication was off, [cannot be changed until you assign one](SETUP.md#assign-an-owner-to-an-existing-profile). Ownership is not checked while authentication is off.

## Endpoints

### Seller profiles

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | Create a profile | `201` |
| `GET` | `/api/profiles` | List profiles | `200` |
| `GET` | `/api/profiles/{id}` | Get one profile | `200` |
| `PUT` | `/api/profiles/{id}` | Replace a profile | `200` |
| `PATCH` | `/api/profiles/{id}` | Update some fields | `200` |
| `GET` | `/api/profiles/search?tag={tag}` | Find profiles by category | `200` |

### Listings

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | Create a listing | `201` |
| `GET` | `/api/listings` | List listings | `200` |
| `GET` | `/api/listings/{id}` | Get one listing | `200` |
| `PUT` | `/api/listings/{id}` | Replace a listing | `200` |
| `PATCH` | `/api/listings/{id}` | Update some fields | `200` |
| `GET` | `/api/listings/search?tag={tag}` | Find listings by tag | `200` |
| `GET` | `/api/listings/by-owner/{ownerId}` | List one seller's listings | `200` |

### Health

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Confirm that the API is responding; returns `status` and `timestamp` | `200` |

`/actuator/health` also checks dependencies such as the database.

There are no `DELETE` endpoints. Creating a record also returns its path in the `Location` header.

## Fields

`POST` and `PUT` require every field below. Responses contain the same fields plus a numeric `id`.

### Seller profile

| Field | Type | Rules |
| --- | --- | --- |
| `shopName` | string | 2–100 characters |
| `contactEmail` | string | Valid email, up to 254 characters, unique regardless of case |
| `shopDescription` | string | 5–1000 characters |
| `makerCategories` | array of strings | Up to 10 tags of 1–40 characters; may be empty |

### Listing

| Field | Type | Rules |
| --- | --- | --- |
| `productName` | string | 2–100 characters |
| `description` | string | 5–1000 characters |
| `categoryTags` | array of strings | Up to 10 tags of 1–40 characters; may be empty |
| `sellerProfileId` | number | ID of an existing seller profile |

Text is trimmed before it is validated. Emails and tags are saved in lowercase, so `Ceramics` comes back as `ceramics`. Tag order is not guaranteed.

## Updating records

- **`PUT`** replaces the whole record, so send every field.
- **`PATCH`** changes only the fields you send. An empty object changes nothing, `null` is rejected with `400`, and an empty array clears the tags.

## Searching and pagination

Tag search matches the whole tag and ignores case: `mug` does not match `mugs`.

Every endpoint that returns a list accepts:

| Parameter | Default | Allowed |
| --- | --- | --- |
| `page` | `0` | 0 or higher; the first page is 0 |
| `size` | `10` | 1–100 |

Results are ordered by `id`, oldest first:

```json
{
  "content": [
    {
      "id": 1,
      "productName": "Glazed tea mug",
      "description": "A hand-thrown mug.",
      "categoryTags": ["drinkware"],
      "sellerProfileId": 1
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

## Errors

Except for `401`, errors have this format. `errors` lists problems by field and is empty when none apply.

```json
{
  "status": 400,
  "message": "Request validation failed",
  "path": "/api/listings",
  "errors": {
    "productName": "size must be between 2 and 100",
    "description": "size must be between 5 and 1000"
  }
}
```

| Status | Meaning |
| --- | --- |
| `400` | Invalid field, parameter or JSON |
| `401` | Missing or invalid token (empty body) |
| `403` | You do not own the seller profile |
| `404` | The profile, listing, seller or path does not exist |
| `405` | The path does not support this method |
| `409` | Another profile already uses this contact email |
| `415` | The request body is not sent as `application/json` |
| `500` | Unexpected server error |

## Walkthrough

Create a seller and their first listing. These PowerShell commands assume that [authentication is off](SETUP.md#option-a-local-profile-without-firebase).

```powershell
$api = "http://localhost:8080"

# 1. Create a seller profile
$shop = Invoke-RestMethod "$api/api/profiles" -Method Post -ContentType "application/json" -Body (@{
  shopName        = "Clay Studio"
  contactEmail    = "hello@claystudio.example"
  shopDescription = "Small-batch stoneware."
  makerCategories = @("ceramics", "home")
} | ConvertTo-Json)

# 2. Create a listing for that seller
$listing = Invoke-RestMethod "$api/api/listings" -Method Post -ContentType "application/json" -Body (@{
  productName     = "Glazed tea mug"
  description     = "A hand-thrown mug."
  categoryTags    = @("ceramics", "drinkware")
  sellerProfileId = $shop.id
} | ConvertTo-Json)

# 3. Find it by tag
Invoke-RestMethod "$api/api/listings/search?tag=drinkware"

# 4. Change only the description
Invoke-RestMethod "$api/api/listings/$($listing.id)" -Method Patch -ContentType "application/json" `
  -Body '{"description":"A hand-thrown mug with a blue glaze."}'
```

With authentication on, add `-Headers @{ Authorization = "Bearer $token" }` to each request.

The same first request with curl, for macOS or Linux:

```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{"shopName":"Clay Studio","contactEmail":"hello@claystudio.example","shopDescription":"Small-batch stoneware.","makerCategories":["ceramics","home"]}'
```
