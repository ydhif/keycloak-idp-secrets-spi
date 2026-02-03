package com.neodyr.keycloak.provider;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.keycloak.models.IdentityProviderModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.services.managers.AppAuthManager;
import org.keycloak.services.managers.AuthenticationManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class IdpSecretsResource {

    private final KeycloakSession session;
    private final AuthenticationManager.AuthResult auth;

    public IdpSecretsResource(KeycloakSession session) {
        this(session, new AppAuthManager.BearerTokenAuthenticator(session).authenticate());
    }

    // Constructor for testing
    IdpSecretsResource(KeycloakSession session, AuthenticationManager.AuthResult auth) {
        this.session = session;
        this.auth = auth;
    }

    @GET
    @Path("")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getIdentityProviders() {
        if (auth == null) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }

        if (!hasViewIdpRole()) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(Map.of("error", "Requires view-identity-providers role"))
                    .build();
        }

        RealmModel realm = session.getContext().getRealm();
        List<Map<String, Object>> idps = realm.getIdentityProvidersStream()
                .map(this::toRepresentation)
                .collect(Collectors.toList());

        return Response.ok(idps).build();
    }

    @GET
    @Path("/{alias}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getIdentityProvider(@PathParam("alias") String alias) {
        if (auth == null) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }

        if (!hasViewIdpRole()) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(Map.of("error", "Requires view-identity-providers role"))
                    .build();
        }

        RealmModel realm = session.getContext().getRealm();
        IdentityProviderModel idp = realm.getIdentityProviderByAlias(alias);

        if (idp == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Identity provider not found"))
                    .build();
        }

        return Response.ok(toRepresentation(idp)).build();
    }

    boolean hasViewIdpRole() {
        var token = auth.getToken();
        var resourceAccess = token.getResourceAccess("realm-management");

        if (resourceAccess != null) {
            return resourceAccess.isUserInRole("view-identity-providers");
        }

        return false;
    }

    Map<String, Object> toRepresentation(IdentityProviderModel idp) {
        Map<String, Object> rep = new HashMap<>();
        rep.put("alias", idp.getAlias());
        rep.put("displayName", idp.getDisplayName());
        rep.put("providerId", idp.getProviderId());
        rep.put("enabled", idp.isEnabled());
        rep.put("trustEmail", idp.isTrustEmail());
        rep.put("firstBrokerLoginFlowAlias", idp.getFirstBrokerLoginFlowId());

        Map<String, String> config = new HashMap<>(idp.getConfig());
        rep.put("config", config);

        return rep;
    }
}
