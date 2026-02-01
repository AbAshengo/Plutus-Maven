package org.wkd.RestService;

import javax.ws.rs.ApplicationPath;
import org.glassfish.jersey.server.ResourceConfig;

@ApplicationPath("/abr")
public class RestCheckPoint extends ResourceConfig {

    public RestCheckPoint(){
        packages("org.wkd.RestService");
        packages("org.wkd.RestService.Filters");
        register(org.glassfish.jersey.jackson.JacksonFeature.class);
    }
}
