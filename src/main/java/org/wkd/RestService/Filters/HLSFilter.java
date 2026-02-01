package org.wkd.RestService.Filters;

import org.wkd.CustomModules.HttpCallType;

import javax.annotation.Priority;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;

@AuthStamped
@Provider
@Priority(1)
public class HLSFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext reqContext) throws IOException, NullPointerException {
        boolean rejectable = false;

        if(Objects.nonNull(reqContext)){
            String AuthKey = reqContext.getHeaderString("stamp");
            rejectable = !Objects.nonNull(AuthKey);
            if(!rejectable) rejectable = AuthKey.isEmpty();

            if(rejectable)
                reqContext.abortWith(Response.status(401).entity(new HttpCallType("Call doesn't have valid Stamp", Map.of("error", "Failed Authentication."))).build());
        }
    }
}
