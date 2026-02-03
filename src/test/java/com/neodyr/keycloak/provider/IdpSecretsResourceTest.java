package com.neodyr.keycloak.provider;

import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.keycloak.models.IdentityProviderModel;
import org.keycloak.models.KeycloakContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.representations.AccessToken;
import org.keycloak.services.managers.AuthenticationManager;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdpSecretsResourceTest {

    @Mock
    private KeycloakSession session;

    @Mock
    private AuthenticationManager.AuthResult auth;

    @Mock
    private KeycloakContext context;

    @Mock
    private RealmModel realm;

    @Mock
    private AccessToken token;

    @Mock
    private AccessToken.Access resourceAccess;

    @Test
    void getIdentityProviders_withoutAuth_returnsUnauthorized() {
        var resource = new IdpSecretsResource(session, null);

        Response response = resource.getIdentityProviders();

        assertEquals(Response.Status.UNAUTHORIZED.getStatusCode(), response.getStatus());
    }

    @Test
    void getIdentityProviders_withoutRole_returnsForbidden() {
        when(auth.getToken()).thenReturn(token);
        when(token.getResourceAccess("realm-management")).thenReturn(null);

        var resource = new IdpSecretsResource(session, auth);

        Response response = resource.getIdentityProviders();

        assertEquals(Response.Status.FORBIDDEN.getStatusCode(), response.getStatus());
    }

    @Test
    void getIdentityProviders_withViewRole_returnsIdps() {
        when(session.getContext()).thenReturn(context);
        when(context.getRealm()).thenReturn(realm);
        when(auth.getToken()).thenReturn(token);
        when(token.getResourceAccess("realm-management")).thenReturn(resourceAccess);
        when(resourceAccess.isUserInRole("view-identity-providers")).thenReturn(true);

        IdentityProviderModel idp = createMockIdp("google", "Google", "my-secret-123");
        when(realm.getIdentityProvidersStream()).thenReturn(Stream.of(idp));

        var resource = new IdpSecretsResource(session, auth);

        Response response = resource.getIdentityProviders();

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> body = (List<Map<String, Object>>) response.getEntity();
        assertEquals(1, body.size());
        assertEquals("google", body.get(0).get("alias"));

        @SuppressWarnings("unchecked")
        Map<String, String> config = (Map<String, String>) body.get(0).get("config");
        assertEquals("my-secret-123", config.get("clientSecret"));
    }

    @Test
    void getIdentityProvider_notFound_returns404() {
        when(session.getContext()).thenReturn(context);
        when(context.getRealm()).thenReturn(realm);
        when(auth.getToken()).thenReturn(token);
        when(token.getResourceAccess("realm-management")).thenReturn(resourceAccess);
        when(resourceAccess.isUserInRole("view-identity-providers")).thenReturn(true);
        when(realm.getIdentityProviderByAlias("unknown")).thenReturn(null);

        var resource = new IdpSecretsResource(session, auth);

        Response response = resource.getIdentityProvider("unknown");

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void getIdentityProvider_found_returnsIdpWithSecret() {
        when(session.getContext()).thenReturn(context);
        when(context.getRealm()).thenReturn(realm);
        when(auth.getToken()).thenReturn(token);
        when(token.getResourceAccess("realm-management")).thenReturn(resourceAccess);
        when(resourceAccess.isUserInRole("view-identity-providers")).thenReturn(true);

        IdentityProviderModel idp = createMockIdp("azure", "Azure AD", "azure-secret-456");
        when(realm.getIdentityProviderByAlias("azure")).thenReturn(idp);

        var resource = new IdpSecretsResource(session, auth);

        Response response = resource.getIdentityProvider("azure");

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getEntity();
        assertEquals("azure", body.get("alias"));
        assertEquals("Azure AD", body.get("displayName"));

        @SuppressWarnings("unchecked")
        Map<String, String> config = (Map<String, String>) body.get("config");
        assertEquals("azure-secret-456", config.get("clientSecret"));
    }

    @Test
    void hasViewIdpRole_withViewRole_returnsTrue() {
        when(auth.getToken()).thenReturn(token);
        when(token.getResourceAccess("realm-management")).thenReturn(resourceAccess);
        when(resourceAccess.isUserInRole("view-identity-providers")).thenReturn(true);

        var resource = new IdpSecretsResource(session, auth);

        assertTrue(resource.hasViewIdpRole());
    }

    @Test
    void hasViewIdpRole_withoutViewRole_returnsFalse() {
        when(auth.getToken()).thenReturn(token);
        when(token.getResourceAccess("realm-management")).thenReturn(resourceAccess);
        when(resourceAccess.isUserInRole("view-identity-providers")).thenReturn(false);

        var resource = new IdpSecretsResource(session, auth);

        assertFalse(resource.hasViewIdpRole());
    }

    private IdentityProviderModel createMockIdp(String alias, String displayName, String clientSecret) {
        IdentityProviderModel idp = mock(IdentityProviderModel.class);
        when(idp.getAlias()).thenReturn(alias);
        when(idp.getDisplayName()).thenReturn(displayName);
        when(idp.getProviderId()).thenReturn("oidc");
        when(idp.isEnabled()).thenReturn(true);
        when(idp.isTrustEmail()).thenReturn(false);
        when(idp.getFirstBrokerLoginFlowId()).thenReturn(null);
        when(idp.getConfig()).thenReturn(Map.of(
                "clientId", "my-client-id",
                "clientSecret", clientSecret,
                "authorizationUrl", "https://example.com/auth"
        ));
        return idp;
    }
}
