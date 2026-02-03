package com.neodyr.keycloak.provider;

import org.keycloak.models.KeycloakSession;
import org.keycloak.services.resource.RealmResourceProvider;

public class IdpSecretsResourceProvider implements RealmResourceProvider {

    private final KeycloakSession session;

    public IdpSecretsResourceProvider(KeycloakSession session) {
        this.session = session;
    }

    @Override
    public Object getResource() {
        return new IdpSecretsResource(session);
    }

    @Override
    public void close() {
        // Nothing to close
    }
}
