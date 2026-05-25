package com.spry.ticketBooking.config;

import org.h2.tools.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.SQLException;

@Configuration
public class H2ConsoleConfig {

    /*
     * Starts H2's web console as a standalone server on port 8090, completely
     * separate from the application's Tomcat (port 8082). Using JakartaWebServlet
     * instead caused H2's embedded Jetty to conflict with Tomcat on the same port.
     */
    @Bean(initMethod = "start", destroyMethod = "stop")
    public Server h2WebConsole() throws SQLException {
        return Server.createWebServer("-webPort", "8090", "-webAllowOthers");
    }
}
