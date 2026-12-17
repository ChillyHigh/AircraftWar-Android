package edu.hitsz.network;

/** 联机对战与云排行榜共用的服务地址。 */
public final class NetworkConfig {
    // 模拟器通过此地址访问电脑；真机联调改为电脑的局域网IP。
    private static final String HOST = "10.0.2.2";
    private static final int PORT = 8080;

    public static final String HTTP_BASE = "http://" + HOST + ":" + PORT;
    public static final String BATTLE_URL = "ws://" + HOST + ":" + PORT + "/battle";
    public static final String RANKS_URL = HTTP_BASE + "/api/ranks";

    private NetworkConfig() {
    }
}
