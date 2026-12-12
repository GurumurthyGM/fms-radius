package com.ras;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * RAS: management plane for a FreeRADIUS 3.2 + MySQL 8 AAA deployment.
 *
 * <p>The application never sits in the RADIUS packet path. FreeRADIUS reads
 * the same MySQL tables this app writes, so the app can be scaled, restarted
 * or redeployed without affecting authentication.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RasApplication {

    public static void main(String[] args) {
        SpringApplication.run(RasApplication.class, args);
    }
}
