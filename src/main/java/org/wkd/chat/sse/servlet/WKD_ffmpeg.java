package org.wkd.chat.sse.servlet;

import javax.ws.rs.*;

@Path("/hello-world")
public class WKD_ffmpeg {
    @GET
    @Produces("text/plain")
    public String hello() {
        return "Hello, World!";
    }
}