package com.assurflow.config;

import java.util.List;
import java.util.Set;
import org.apache.tomcat.util.descriptor.web.JspConfigDescriptorImpl;
import org.apache.tomcat.util.descriptor.web.JspPropertyGroup;
import org.apache.tomcat.util.descriptor.web.JspPropertyGroupDescriptorImpl;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Équivalent du {@code <jsp-config>} du web.xml J2EE pour le Tomcat embarqué :
 * toutes les JSP, fragments inclus, sont lues en UTF-8.
 * Le {@code WEB-INF/web.xml} porte la même règle pour un déploiement dans un Tomcat externe.
 */
@Configuration
public class JspConfig {

    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> jspEnUtf8() {
        return factory -> factory.addContextCustomizers(context -> {
            JspPropertyGroup groupe = new JspPropertyGroup();
            groupe.addUrlPattern("*.jsp");
            groupe.setPageEncoding("UTF-8");
            groupe.setTrimWhitespace("true");
            context.setJspConfigDescriptor(new JspConfigDescriptorImpl(
                    List.of(new JspPropertyGroupDescriptorImpl(groupe)), Set.of()));
        });
    }
}
