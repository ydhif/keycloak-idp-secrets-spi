# Keycloak IDP Secrets SPI

A Keycloak SPI that exposes Identity Provider configurations **including secrets** via a custom REST endpoint.

By default, Keycloak's Admin API masks IDP client secrets. This SPI provides an endpoint that returns the full configuration.

## Requirements

- Keycloak 24.x
- Java 17+
- Maven 3.x

## Build

```bash
mvn clean package
```

The JAR will be in `target/idp-secrets-spi-1.0.0.jar`

## Installation

### Docker

```bash
docker run -d --name keycloak \
  -p 8080:8080 \
  -e KEYCLOAK_ADMIN=admin \
  -e KEYCLOAK_ADMIN_PASSWORD=admin \
  -v /path/to/idp-secrets-spi-1.0.0.jar:/opt/keycloak/providers/idp-secrets-spi-1.0.0.jar \
  quay.io/keycloak/keycloak:24.0.1 start-dev
```

### Existing Keycloak (Docker)

```bash
docker cp target/idp-secrets-spi-1.0.0.jar keycloak:/opt/keycloak/providers/
docker restart keycloak
```

### Standalone Keycloak

```bash
cp target/idp-secrets-spi-1.0.0.jar /opt/keycloak/providers/
/opt/keycloak/bin/kc.sh build
systemctl restart keycloak
```

## Configuration

### 1. Create a Client

In Keycloak Admin Console:

1. Go to your realm
2. **Clients** → **Create client**
3. Set **Client ID** (e.g., `test-providers`)
4. Enable **Client authentication**
5. Enable **Service account roles**
6. Save and note the **Client secret** from the Credentials tab

### 2. Assign Role

1. Go to **Clients** → your client → **Service account roles**
2. Click **Assign role**
3. Filter by `realm-management`
4. Select **view-identity-providers**
5. Click **Assign**

## Usage

### Get Token

```bash
TOKEN=$(curl -s -X POST "http://localhost:8080/realms/{realm}/protocol/openid-connect/token" \
  -d "grant_type=client_credentials" \
  -d "client_id=test-providers" \
  -d "client_secret=YOUR_SECRET" | jq -r '.access_token')
```

### List All IDPs (with secrets)

```bash
curl -s "http://localhost:8080/realms/{realm}/idp-secrets" \
  -H "Authorization: Bearer $TOKEN" | jq
```

### Get Specific IDP

```bash
curl -s "http://localhost:8080/realms/{realm}/idp-secrets/{alias}" \
  -H "Authorization: Bearer $TOKEN" | jq
```

## Example Response

```json
[
  {
    "alias": "google",
    "displayName": "Google",
    "providerId": "oidc",
    "enabled": true,
    "trustEmail": false,
    "config": {
      "clientId": "xxx.apps.googleusercontent.com",
      "clientSecret": "GOCSPX-xxxxx",
      "authorizationUrl": "https://accounts.google.com/o/oauth2/v2/auth",
      "tokenUrl": "https://oauth2.googleapis.com/token"
    }
  }
]
```

## API Reference

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/realms/{realm}/idp-secrets` | GET | List all IDPs with secrets |
| `/realms/{realm}/idp-secrets/{alias}` | GET | Get specific IDP by alias |

### Response Codes

| Code | Description |
|------|-------------|
| 200 | Success |
| 401 | Missing or invalid token |
| 403 | Missing `view-identity-providers` role |
| 404 | IDP not found (for specific alias) |

## Security

This SPI exposes sensitive credentials. Ensure:

- Only trusted clients have the `view-identity-providers` role
- Use HTTPS in production
- Rotate secrets regularly

## Running Tests

```bash
mvn test
```

## License

MIT
