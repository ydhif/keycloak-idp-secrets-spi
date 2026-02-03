#!/bin/bash

# Test script for idp-secrets SPI

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8080}"
REALM="${REALM:-master}"
CLIENT_ID="${CLIENT_ID:-test}"
CLIENT_SECRET="${CLIENT_SECRET:-CHANGE_ME}"

echo "Keycloak URL: $KEYCLOAK_URL"
echo "Realm: $REALM"
echo ""

# Get token
echo "1. Getting token..."
RESPONSE=$(curl -s -X POST "${KEYCLOAK_URL}/realms/${REALM}/protocol/openid-connect/token" \
  -d "grant_type=client_credentials" \
  -d "client_id=${CLIENT_ID}" \
  -d "client_secret=${CLIENT_SECRET}")

TOKEN=$(echo "$RESPONSE" | jq -r '.access_token')

if [ "$TOKEN" = "null" ] || [ -z "$TOKEN" ]; then
    echo "Error getting token:"
    echo "$RESPONSE" | jq
    exit 1
fi

echo "Token OK"
echo ""

# Test SPI endpoint
echo "2. Calling /idp-secrets endpoint..."
curl -s "${KEYCLOAK_URL}/realms/${REALM}/idp-secrets" \
  -H "Authorization: Bearer $TOKEN" | jq

echo ""
echo "Done!"
