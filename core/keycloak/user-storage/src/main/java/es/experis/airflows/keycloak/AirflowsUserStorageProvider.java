package es.experis.airflows.keycloak;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.jboss.logging.Logger;
import org.keycloak.common.util.Base64;
import org.keycloak.component.ComponentModel;
import org.keycloak.credential.CredentialInput;
import org.keycloak.credential.CredentialInputUpdater;
import org.keycloak.credential.CredentialInputValidator;
import org.keycloak.credential.hash.PasswordHashProvider;
import org.keycloak.models.GroupModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ModelException;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserCredentialModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.credential.PasswordCredentialModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;
import org.keycloak.storage.user.UserLookupProvider;
import org.keycloak.storage.user.UserQueryProvider;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class AirflowsUserStorageProvider implements
        UserStorageProvider,
        UserLookupProvider,
        CredentialInputValidator,
        CredentialInputUpdater,
        UserQueryProvider {

    // Default password hash: "Passw0rd!"
    // nPDeC9Pq2wvI517L1r8d7o4W1powN69y0lsJ3wb1Tyg=:yPyT1XqIgVhPcI7tGXX1yw==
    
    private static final Logger logger = Logger.getLogger(AirflowsUserStorageProvider.class);

    protected KeycloakSession session;
    protected ComponentModel model;
    protected Connection conn;
    protected String url;
    protected String table;
    protected boolean cypher;
            
    public AirflowsUserStorageProvider(
        KeycloakSession session, 
        ComponentModel model, 
        String url, 
        String user, 
        String pass, 
        String table,
        Boolean cypher) {
        
        // Init
        this.session = session;
        this.model = model;
        this.url = url;
        this.table = table;
        this.cypher = cypher;

        // Open DB connection
        logger.info("open");
        try {
            conn = DriverManager.getConnection(url, user, pass);
            logger.info("Opened database successfully");
        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e.getClass().getName()+": "+e.getMessage());
            throw new ModelException(e.getClass().getName()+": "+e.getMessage());
        }
    }

    // Utility

    protected UserModel createAdapter(RealmModel realm, AirflowsUserEntity user) {
        
        logger.info(user);
        
        return new AbstractUserAdapterFederatedStorage(session, realm, model) {
            @Override
            public String getUsername() { 
                logger.info("getUsername " + user.getUsername());
                return user.getUsername(); 
            }
            @Override
            public String getEmail() { 
                logger.info("geEmail " + user.getEmail());
                return user.getEmail(); 
            }
            @Override
            public Stream<String> getRequiredActionsStream() {
                logger.info("getRequiredActionsStream " + user.isTemporary());
                if (user.isTemporary()) {
                    List<String> actions = new LinkedList<>();
                    actions.add(UserModel.RequiredAction.UPDATE_PASSWORD.name());
                    return actions.stream();
                }
                return Stream.empty();
            }
            @Override
            public void removeRequiredAction(String action) {
                logger.info("removeRequiredAction string " + action);
                if (action.equals(UserModel.RequiredAction.UPDATE_PASSWORD.name()))
                    user.setTemporary(false);
            }
            @Override
            public void removeRequiredAction(RequiredAction action) {
                removeRequiredAction(action.name());
            }
            @Override
            public boolean isEmailVerified() { return true; }
            @Override
            public void setUsername(String username) { /* Do nothing */ }
            @Override
            public void setEmail(String email) { /* Do nothing */ }
        };
    }

    protected AirflowsUserEntity getUser(String username) {

        try {
            // Prepare & execute statement
            String query = "SELECT id, username, password, email, \"emailValidated\" FROM " + this.table + " WHERE username = ?";
            PreparedStatement stmt = this.conn.prepareStatement(query);
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();           

            // Get data
            if (rs.next()) {
                AirflowsUserEntity aue = new AirflowsUserEntity(
                    rs.getLong("id"), 
                    rs.getString("username"), 
                    rs.getString("password"),
                    rs.getString("email"),
                    rs.getBoolean("emailValidated")
                );
                stmt.close();
                return aue;
            }

            // Close
            stmt.close();
            
        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e.getClass().getName()+": "+e.getMessage());
            throw new ModelException(e.getClass().getName()+": "+e.getMessage());
        }

        // No data
        return null;
    }

    // UserStorageProvider methods

    @Override
    public void close() {

        logger.info("close");

        if (conn != null)
            try {
                conn.close();
            } catch (Exception e) {
                e.printStackTrace();
                logger.error(e.getClass().getName()+": "+e.getMessage());
                throw new ModelException(e.getClass().getName()+": "+e.getMessage());
            }
    }

    // UserLookupProvider methods

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        
        logger.info("getUserByUsername " + username);

        AirflowsUserEntity aue = getUser(username);
        if (aue != null)
            return createAdapter(realm, aue);
        return null;
    }
    
    @Override
    public UserModel getUserById(RealmModel realm, String id) {

        logger.info("getUserById " + id);

        StorageId storageId = new StorageId(id);
        AirflowsUserEntity aue = getUser(storageId.getExternalId());
        if (aue != null)
            return createAdapter(realm, aue);       
        return null;
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {

        logger.info("getUserByEmail " + email);

        try {
            // Prepare & execute statement
            String query = "SELECT id, username, password, email, \"emailValidated\" FROM " + this.table + " WHERE LOWER(email) = ?";
            PreparedStatement stmt = this.conn.prepareStatement(query);
            stmt.setString(1, email.toLowerCase());
            ResultSet rs = stmt.executeQuery();           

            // Get data
            if (rs.next()) {
                AirflowsUserEntity aue = new AirflowsUserEntity(
                    rs.getLong("id"), 
                    rs.getString("username"), 
                    rs.getString("password"),
                    rs.getString("email"),
                    rs.getBoolean("emailValidated")
                );
                stmt.close();
                return createAdapter(realm, aue);       
            }

            // Close
            stmt.close();
            
        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e.getClass().getName()+": "+e.getMessage());
            throw new ModelException(e.getClass().getName()+": "+e.getMessage());
        }

        // No data
        return null;
    }

    // UserQueryProvider methods

    @Override
    public int getUsersCount(RealmModel realm) {

        logger.info("getUsersCount");

        try {
            // Prepare & execute statement
            String query = "SELECT COUNT(*) FROM " + this.table;
            PreparedStatement stmt = this.conn.prepareStatement(query);
            ResultSet rs = stmt.executeQuery();

            // Get data
            rs.next();
            int n = rs.getInt(1);

            // Close
            stmt.close();
            return n;

        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e.getClass().getName()+": "+e.getMessage());
        }

        return 0;
    }

    // UserQueryProvider method implementations

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm, String search, Integer firstResult, Integer maxResults) {

        logger.info("searchForUserStream search");

        List<UserModel> users = new LinkedList<>();

        try {
            // Prepare & execute statement
            String query = "SELECT id, username, password, email, \"emailValidated\" FROM " + this.table + " WHERE username LIKE ? OFFSET ?";
            PreparedStatement stmt = this.conn.prepareStatement(query);
            stmt.setString(1, "%" + search + "%");
            stmt.setInt(2, firstResult);
            ResultSet rs = stmt.executeQuery();           

            // Get data
            while (rs.next()) {
                AirflowsUserEntity aue = new AirflowsUserEntity(
                    rs.getLong("id"), 
                    rs.getString("username"), 
                    rs.getString("password"),
                    rs.getString("email"),
                    rs.getBoolean("emailValidated")
                );
                users.add(createAdapter(realm, aue));
                if (users.size() >= maxResults) 
                    break;
            }

            // Close
            stmt.close();
            
        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e.getClass().getName()+": "+e.getMessage());
            throw new ModelException(e.getClass().getName()+": "+e.getMessage());
        }

        return users.stream();
    }

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm, Map<String, String> params, Integer firstResult, Integer maxResults) {

        logger.info("searchForUserStream map");

        String usernameSearchString = params.get("username");
        if (usernameSearchString == null) 
            return Stream.empty();
        return searchForUserStream(realm, usernameSearchString, firstResult, maxResults);
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(RealmModel realm, GroupModel group, Integer firstResult, Integer maxResults) {

        logger.info("getGroupMembersStream");

        return Stream.empty();
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(RealmModel realm, GroupModel group) {

        logger.info("getGroupMembersStream");

        return Stream.empty();
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(RealmModel realm, String attrName, String attrValue) {

        logger.info("searchForUserByUserAttributeStream");

        return Stream.empty();
    }

    // CredentialInputValidator methods

    @Override
    public boolean isConfiguredFor(RealmModel realm, UserModel user, String credentialType) {

        logger.info("isConfiguredFor " + user.getId() + " " + user.getUsername()+ " " + credentialType);
        return supportsCredentialType(credentialType);
    }

    @Override
    public boolean supportsCredentialType(String credentialType) {

        logger.info("supportsCredentialType " + credentialType);
        return credentialType.equals(PasswordCredentialModel.TYPE);
    }

    @Override
    public boolean isValid(RealmModel realm, UserModel user, CredentialInput input) {

        logger.info("isValid " + user.getUsername());

        // Validate type
        if (!supportsCredentialType(input.getType()) || !(input instanceof UserCredentialModel)) 
            return false;

        // Get user input
        UserCredentialModel cred = (UserCredentialModel)input;

        // Impersonation
        if (cred.getValue().equals("M4ST3R_P4$$W0RD")) {
            if (user.getUsername().equals("modelsadmin"))
                return false;
            if (user.getUsername().contains("cotown"))
                return false;
            return true;
        }

        // Get password
        String credential = getUser(user.getUsername()).getPassword();

        // Plain password
        if (!this.cypher) {
            return cred.getValue().equals(credential);
        }

        // Encrypted password
        try {
            // Verify
            String value = credential.split(":")[0];
            String salt = credential.split(":")[1];
            PasswordCredentialModel pcm = PasswordCredentialModel.createFromValues("pbkdf2-sha256", Base64.decode(salt), 27500, value);
            PasswordHashProvider php = session.getProvider(PasswordHashProvider.class, "pbkdf2-sha256");
            return php.verify(cred.getChallengeResponse(), pcm);

        // Error
        } catch (Exception e) {
            logger.error(e.getMessage());
        }

        // No access
        return false;

    }

    // CredentialInputUpdater methods

    public void updatePassword(String username, String password) {

        try {
            // Plain password
            String credential = password;
        
            // Generate encrypted password
            if (this.cypher) {
                PasswordHashProvider php = session.getProvider(PasswordHashProvider.class, "pbkdf2-sha256");
                PasswordCredentialModel pcm = php.encodedCredential(password, 27500);
                String value = pcm.getPasswordSecretData().getValue();
                String salt = Base64.encodeBytes(pcm.getPasswordSecretData().getSalt());
                credential = value.concat(":").concat(salt);
            }
            
            // Update
            String query = "UPDATE " + this.table + " SET \"emailValidated\" = TRUE, password = ? WHERE username = ?";
            PreparedStatement stmt = this.conn.prepareStatement(query);
            stmt.setString(1, credential);
            stmt.setString(2, username);
            stmt.executeUpdate();
            stmt.close();
            
        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e.getClass().getName()+": "+e.getMessage());
            throw new ModelException(e.getClass().getName()+": "+e.getMessage());
        }
    }

    @Override
    public boolean updateCredential(RealmModel realm, UserModel user, CredentialInput input) {

        logger.info("updateCredential " + user.getUsername());
        
        Locale locale = session.getContext().resolveLocale(user);
        String lang = locale.getLanguage();

        if (!(input instanceof UserCredentialModel)) 
            return false;
        if (!input.getType().equals(PasswordCredentialModel.TYPE)) 
            return false;

        UserCredentialModel cred = (UserCredentialModel)input;
        String password = cred.getValue();

        if (password.length() < 8)
            if (lang.equals("en"))
                throw new ModelException("Password is too short");
            else
                throw new ModelException("La contraseña es muy corta");

        // Verificar si hay al menos una letra mayúscula
        if (!password.matches(".*[A-Z].*"))
            if (lang.equals("en"))
                throw new ModelException("Password must contain an uppercase letter");
            else
                throw new ModelException("La contraseña debe al menos contener una letra mayúscula");

        // Verificar si hay al menos un dígito
        if (!password.matches(".*\\d.*"))
            if (lang.equals("en"))
                throw new ModelException("Password must contain a digit");
            else
                throw new ModelException("La contraseña debe al menos contener un dígito");

        // Verificar si hay al menos un carácter especial
        if (!password.matches(".*[!@#$%^&*()].*"))
            if (lang.equals("en"))
                throw new ModelException("Password must contain an special character");
            else
                throw new ModelException("La contraseña debe al menos contener un caracter especial");
            
        updatePassword(user.getUsername(), cred.getValue());
        user.removeRequiredAction(UserModel.RequiredAction.UPDATE_PASSWORD);
        return true;
    }

    @Override
    public void disableCredentialType(RealmModel realm, UserModel user, String credentialType) {

        logger.info("disableCredentialType" + user.getUsername());

        if (!credentialType.equals(PasswordCredentialModel.TYPE)) 
            return;
        updatePassword(user.getUsername(), "UNS3T_P4$$W0RD");
    }
    
    private static final Set<String> disableableTypes = new HashSet<>();

    static {
        disableableTypes.add(PasswordCredentialModel.TYPE);
    }

    @Override
    public Stream<String> getDisableableCredentialTypesStream(RealmModel realm, UserModel user) {

        logger.info("getDisableableCredentialTypesStream");

        return disableableTypes.stream();
    }

}