package edu.hitsz.network;

import okhttp3.OkHttpClient;

/** HTTP请求与WebSocket连接复用同一个客户端。 */
public final class NetworkClient {
    private static final OkHttpClient CLIENT = new OkHttpClient();

    private NetworkClient() {
    }

    public static OkHttpClient getClient() {
        return CLIENT;
    }
}
