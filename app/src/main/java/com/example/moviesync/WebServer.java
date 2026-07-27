package com.example.moviesync;

import android.content.Context;
import fi.iki.elonen.NanoHTTPD;
import java.io.InputStream;

public class WebServer extends NanoHTTPD {
    private Context context;

    public WebServer(Context context, int port) {
        super(port);
        this.context = context;
    }

    @Override
    public Response serve(IHTTPSession session) {
        try {
            InputStream is = context.getAssets().open("index.html");
            return newChunkedResponse(Response.Status.OK, "text/html", is);
        } catch (Exception e) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Error loading web page");
        }
    }
}