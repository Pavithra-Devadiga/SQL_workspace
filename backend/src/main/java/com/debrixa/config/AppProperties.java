package com.debrixa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Cors cors = new Cors();
    private final Jwt jwt = new Jwt();
    private final Admin admin = new Admin();
    private final Auth auth = new Auth();
    private final Grading grading = new Grading();

    public Cors getCors() { return cors; }
    public Jwt getJwt() { return jwt; }
    public Admin getAdmin() { return admin; }
    public Auth getAuth() { return auth; }
    public Grading getGrading() { return grading; }

    public static class Cors {
        private String allowedOrigins = "http://localhost:5500,http://127.0.0.1:5500,http://localhost:3000,http://127.0.0.1:3000,http://localhost:5173,http://127.0.0.1:5173";
        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Jwt {
        private String secret = "";
        private long expirationSeconds = 86400;
        private String cookieName = "debrixa_session";
        private boolean cookieSecure = false;
        private String cookieSameSite = "Lax";

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationSeconds() { return expirationSeconds; }
        public void setExpirationSeconds(long expirationSeconds) { this.expirationSeconds = expirationSeconds; }
        public String getCookieName() { return cookieName; }
        public void setCookieName(String cookieName) { this.cookieName = cookieName; }
        public boolean isCookieSecure() { return cookieSecure; }
        public void setCookieSecure(boolean cookieSecure) { this.cookieSecure = cookieSecure; }
        public String getCookieSameSite() { return cookieSameSite; }
        public void setCookieSameSite(String cookieSameSite) { this.cookieSameSite = cookieSameSite; }
    }

    public static class Admin {
        private String email = "";
        private String password = "";
        private String name = "Administrator";
        private boolean syncPassword = false;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public boolean isSyncPassword() { return syncPassword; }
        public void setSyncPassword(boolean syncPassword) { this.syncPassword = syncPassword; }
    }

    public static class Auth {
        private String googleClientId = "";
        private String brevoApiKey = "";
        private String mailFrom = "";
        private String frontendUrl = "http://localhost:5500/Debrixa%20SQL%20Platform%20(Upgraded).html";
        private int resetTokenMinutes = 30;

        public String getGoogleClientId() { return googleClientId; }
        public void setGoogleClientId(String googleClientId) { this.googleClientId = googleClientId; }
        public String getBrevoApiKey() { return brevoApiKey; }
        public void setBrevoApiKey(String brevoApiKey) { this.brevoApiKey = brevoApiKey; }
        public String getMailFrom() { return mailFrom; }
        public void setMailFrom(String mailFrom) { this.mailFrom = mailFrom; }
        public String getFrontendUrl() { return frontendUrl; }
        public void setFrontendUrl(String frontendUrl) { this.frontendUrl = frontendUrl; }
        public int getResetTokenMinutes() { return resetTokenMinutes; }
        public void setResetTokenMinutes(int resetTokenMinutes) { this.resetTokenMinutes = resetTokenMinutes; }
    }

    public static class Grading {
        private int queryTimeoutSeconds = 2;
        private int maxRows = 500;

        public int getQueryTimeoutSeconds() { return queryTimeoutSeconds; }
        public void setQueryTimeoutSeconds(int queryTimeoutSeconds) { this.queryTimeoutSeconds = queryTimeoutSeconds; }
        public int getMaxRows() { return maxRows; }
        public void setMaxRows(int maxRows) { this.maxRows = maxRows; }
    }
}
