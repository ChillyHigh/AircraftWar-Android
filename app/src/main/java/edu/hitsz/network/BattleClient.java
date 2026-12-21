package edu.hitsz.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import org.json.JSONException;
import org.json.JSONObject;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/** 对战连接只负责消息收发，页面回调统一在主线程执行。 */
public final class BattleClient {
    public interface Listener {
        void onWaiting();
        void onStart(String roomId, int playerId);
        void onState(int score1, int score2, boolean dead1, boolean dead2);
        void onResult(int score1, int score2, int winner);
        void onInterrupted(String reason);
    }

    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WebSocket socket;
    private volatile boolean closed;

    public BattleClient(Listener listener) {
        this.listener = listener;
    }

    public void connect(String difficulty) {
        socket = NetworkClient.getClient().newWebSocket(
                new Request.Builder().url(NetworkConfig.BATTLE_URL).build(),
                new WebSocketListener() {
                    @Override public void onOpen(WebSocket webSocket, Response response) {
                        if (closed) {
                            webSocket.close(1000, "页面已退出");
                            return;
                        }
                        try {
                            webSocket.send(new JSONObject().put("type", "JOIN")
                                    .put("difficulty", difficulty).toString());
                        } catch (JSONException e) {
                            interrupt("加入对战失败");
                        }
                    }
                    @Override public void onMessage(WebSocket webSocket, String text) {
                        try {
                            JSONObject message = new JSONObject(text);
                            switch (message.getString("type")) {
                                case "WAITING": deliver(listener::onWaiting); break;
                                case "START": {
                                    String room = message.getString("roomId");
                                    int player = message.getInt("playerId");
                                    deliver(() -> listener.onStart(room, player));
                                    break;
                                }
                                case "STATE": {
                                    JSONObject scores = message.getJSONObject("scores");
                                    JSONObject dead = message.getJSONObject("dead");
                                    int a = scores.getInt("1"), b = scores.getInt("2");
                                    boolean da = dead.getBoolean("1"), db = dead.getBoolean("2");
                                    deliver(() -> listener.onState(a, b, da, db));
                                    break;
                                }
                                case "RESULT": {
                                    JSONObject scores = message.getJSONObject("scores");
                                    int a = scores.getInt("1"), b = scores.getInt("2");
                                    int winner = message.getInt("winner");
                                    deliver(() -> listener.onResult(a, b, winner));
                                    break;
                                }
                                case "INTERRUPTED": interrupt(message.getString("reason")); break;
                                default: interrupt("收到未知对战消息");
                            }
                        } catch (JSONException e) {
                            interrupt("对战消息格式错误");
                        }
                    }
                    @Override public void onFailure(WebSocket webSocket, Throwable error, Response response) {
                        Log.e("BattleClient", "连接失败：" + NetworkConfig.BATTLE_URL, error);
                        interrupt("对战连接失败：" + error.getMessage());
                    }
                    @Override public void onClosing(WebSocket webSocket, int code, String reason) {
                        webSocket.close(code, reason);
                        interrupt("对战连接已关闭");
                    }
                });
    }

    private void deliver(Runnable action) {
        handler.post(() -> { if (!closed) action.run(); });
    }

    private void interrupt(String reason) {
        deliver(() -> listener.onInterrupted(reason));
    }

    public void sendScore(int score) { send("SCORE", score); }
    public void sendDead(int score) { send("DEAD", score); }

    private void send(String type, int score) {
        try {
            if (!socket.send(new JSONObject().put("type", type).put("score", score).toString())) {
                interrupt("对战消息发送失败");
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public void close() {
        closed = true;
        handler.removeCallbacksAndMessages(null);
        // 权限申请期间尚未创建连接。
        if (socket != null) socket.close(1000, "退出对战");
    }
}
