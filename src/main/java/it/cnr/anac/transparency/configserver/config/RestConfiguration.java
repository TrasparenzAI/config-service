package it.cnr.anac.transparency.configserver.config;

import it.cnr.anac.transparency.configserver.data.Property;
import it.cnr.anac.transparency.configserver.data.PropertyProfileValidator;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.core.event.ValidatingRepositoryEventListener;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

@Configuration
public class RestConfiguration implements RepositoryRestConfigurer {

    @Override
    public void configureRepositoryRestConfiguration(
            RepositoryRestConfiguration config, CorsRegistry cors) {
        config.exposeIdsFor(Property.class);
    }

    /**
     * Profilo delle proprietà validato in creazione (POST) e modifica (PUT/PATCH):
     * in caso di profilo non valido la risposta è HTTP 400.
     */
    @Override
    public void configureValidatingRepositoryEventListener(
            ValidatingRepositoryEventListener validatingListener) {
        PropertyProfileValidator validator = new PropertyProfileValidator();
        validatingListener.addValidator("beforeCreate", validator);
        validatingListener.addValidator("beforeSave", validator);
    }
}