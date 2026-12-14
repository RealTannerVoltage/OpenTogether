package com.rtm516.mcxboxbroadcast.core.http;

import java.io.IOException;

interface HttpEngine {
    <T> HttpResponse<T> send(HttpClient client, HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException;
}
