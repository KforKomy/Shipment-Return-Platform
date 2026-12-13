package com.shipmentplatform.yourapp.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Mail mail = new Mail();
    private Google google = new Google();
    private Seed seed = new Seed();

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:3000", "http://localhost:5173");
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private String issuer = "shipment-return-platform";
        private String audience = "shipment-return-users";
        private long accessExpirationMs = 900_000L;
        private long refreshExpirationMs = 604_800_000L;
    }

    @Getter
    @Setter
    public static class Mail {
        private boolean enabled = false;
        private String appsScriptUrl = "";
        private String appsScriptSecret = "";
        private String from = "no-reply@example.com";
        private String fromName = "No Reply";
        private String frontendResetUrl = "http://localhost:3000/reset-password";
    }

    @Getter
    @Setter
    public static class Google {
        private String clientId = "";
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean adminEnabled = false;
        private String adminEmail = "";
        private String adminPassword = "";
        private String adminName = "System Admin";
    }
}
