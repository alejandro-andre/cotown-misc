package es.experis.airflows.keycloak;

import org.jboss.logging.Logger;
import org.keycloak.component.ComponentModel;
import org.keycloak.component.ComponentValidationException;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;
import org.keycloak.storage.UserStorageProviderFactory;

import java.util.List;

public class AirflowsUserStorageProviderFactory implements UserStorageProviderFactory<AirflowsUserStorageProvider> {

    private static final Logger logger = Logger.getLogger(AirflowsUserStorageProviderFactory.class);
    protected static final List<ProviderConfigProperty> configMetadata;
    public static final String PROVIDER_NAME = "Airflows";

    static {
        logger.info("ProviderConfigurationBuilder");
        configMetadata = ProviderConfigurationBuilder.create()
                .property().name("url")
                .type(ProviderConfigProperty.STRING_TYPE)
                .label("Database URL (v0.10)")
                .defaultValue("jdbc:postgresql://db:5432/niledb")
                .helpText("URL to Airflows database containing users tables")
            .add()
                .property().name("table")
                .type(ProviderConfigProperty.STRING_TYPE)
                .label("Database table")
                .defaultValue("\"Models\".\"User\"")
                .helpText("Table containing users info")
            .add()
                .property().name("user")
                .type(ProviderConfigProperty.STRING_TYPE)
                .label("User")
                .defaultValue("postgres")
                .helpText("Database user")
            .add()
                .property().name("pass")
                .type(ProviderConfigProperty.PASSWORD)
                .label("Password")
                .defaultValue("")
                .helpText("Database password")
            .add()
                .property().name("cypher")
                .type(ProviderConfigProperty.BOOLEAN_TYPE)
                .label("Use PKBDF2 cypher")
                .defaultValue(false)
                .helpText("Use PKBDF2 cypher")
            .add()
        .build();
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        logger.info("getConfigProperties");
        return configMetadata;
    }

    @Override
    public void validateConfiguration(KeycloakSession session, RealmModel realm, ComponentModel config) throws ComponentValidationException {
        logger.info("validateConfiguration");
        String url = config.getConfig().getFirst("url");
        if (url == null) throw new ComponentValidationException("URL must be specified");
        String table = config.getConfig().getFirst("table");
        if (table == null) throw new ComponentValidationException("Table must be specified");
        String user = config.getConfig().getFirst("user");
        if (user == null) throw new ComponentValidationException("User must be specified");
        String pass = config.getConfig().getFirst("pass");
        if (pass == null) throw new ComponentValidationException("Password must be specified");
    }

    @Override
    public String getId() {
        logger.info("getId " + PROVIDER_NAME);
        return PROVIDER_NAME;
    }

    @Override
    public AirflowsUserStorageProvider create(KeycloakSession session, ComponentModel model) {
        logger.info("create");
        return new AirflowsUserStorageProvider(session, model, 
            model.getConfig().getFirst("url"),
            model.getConfig().getFirst("user"),
            model.getConfig().getFirst("pass"),
            model.getConfig().getFirst("table"),
            Boolean.parseBoolean(model.getConfig().getFirst("cypher"))
        );
    }
}
