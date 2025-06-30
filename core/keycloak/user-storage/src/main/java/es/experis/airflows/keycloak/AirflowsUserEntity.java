package es.experis.airflows.keycloak;

class AirflowsUserEntity {

    private Long id;
    private String username;
    private String password;
    private String email;
    private boolean isTemporary;

    AirflowsUserEntity() {
    }

    AirflowsUserEntity(Long i, String u, String p, String e, boolean b) { 
        this.id = i;
        this.username = u; 
        this.password = p; 
        this.email = e; 
        this.isTemporary = !b;
    }

    public Long getId() {
        return this.id;
    }

    public String getUsername() { 
        return this.username; 
    }
    
    public String getPassword() { 
        return this.password; 
    }
    
    public String getEmail() { 
        return this.email; 
    }
 
    public boolean isTemporary() {
        return this.isTemporary;
    }

    public void setTemporary(boolean b) {
        this.isTemporary = b;
    }

    public String toString() { 
        return ">>USER: " + this.username + ":" + this.password + ":" + this.email + ":" + this.isTemporary; 
    }
}