package com.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ValveBase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;

import java.io.IOException;

@Configuration
public class RootRedirectConfig {

    private static final String ROOT = "/";

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> redirectRootToApiDocs(
            @Value("${server.servlet.context-path}") String contextPath) {
        return factory -> factory.addEngineValves(new RootRedirect(contextPath + "/swagger-ui.html"));
    }

    private static final class RootRedirect extends ValveBase {

        private final String target;

        private RootRedirect(String target) {
            super(true);
            this.target = target;
        }

        @Override
        public void invoke(Request request, Response response) throws IOException, ServletException {
            if (ROOT.equals(request.getRequestURI())) {
                response.setStatus(HttpServletResponse.SC_FOUND);
                response.setHeader(HttpHeaders.LOCATION, target);
                return;
            }
            getNext().invoke(request, response);
        }
    }
}
