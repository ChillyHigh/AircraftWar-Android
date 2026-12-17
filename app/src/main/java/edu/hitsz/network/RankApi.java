package edu.hitsz.network;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import edu.hitsz.DAO.UserData;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 云排行榜的 HTTP 客户端：上传本局成绩、按难度和玩法查询前 20 条。
 *
 * <p>使用 {@link NetworkClient#getClient()} 的共享 OkHttpClient 发起异步请求，
 * 回调统一 post 到主线程 Handler。{@link #cancel()} 取消本页面发起的请求，
 * 并丢弃尚未交付的回调；连续查询时只保留最新一次的结果。</p>
 */
public class RankApi {

    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.get("application/json; charset=utf-8");

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();

    /**
     * 是否已经 cancel；cancel 之后本实例不再发起新请求，也不再交付回调。
     */
    private boolean cancelled = false;

    private Call uploadCall;
    private Call queryCall;

    /**
     * 查询序号：每次 query 自增，回调交付时只有序号最新的那次才生效。
     */
    private int queryGeneration = 0;

    public interface UploadCallback {
        void onSuccess(UserData record);

        void onFailure(String message);
    }

    public interface QueryCallback {
        void onSuccess(List<UserData> records);

        void onFailure(String message);
    }

    /**
     * 上传一条成绩。
     *
     * @param submissionId 本局上传唯一编号（同一局重试传相同值）
     * @param username     玩家姓名
     * @param score        本局得分
     * @param difficulty   难度：easy / normal / hard
     * @param mode         玩法：single / battle
     * @param time         本局时间
     * @param callback     成功返回服务端记录，失败返回提示信息
     */
    public void upload(String submissionId, String username, int score,
                       String difficulty, String mode, String time,
                       UploadCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("submissionId", submissionId);
            body.put("username", username);
            body.put("score", score);
            body.put("difficulty", difficulty);
            body.put("mode", mode);
            body.put("time", time);
        } catch (JSONException e) {
            deliverUpload(callback, null, "上传参数错误: " + e.getMessage());
            return;
        }

        Request request = new Request.Builder()
                .url(NetworkConfig.RANKS_URL)
                .post(RequestBody.create(body.toString(), JSON_MEDIA_TYPE))
                .build();
        Call call = NetworkClient.getClient().newCall(request);
        synchronized (lock) {
            if (cancelled) {
                return;
            }
            uploadCall = call;
        }
        call.enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (call.isCanceled()) {
                    return;
                }
                deliverUpload(callback, null, "上传失败: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (Response resp = response) {
                    int code = resp.code();
                    String text = resp.body() == null ? "" : resp.body().string();
                    if (code != 201 && code != 200) {
                        deliverUpload(callback, null, "上传失败: HTTP " + code);
                        return;
                    }
                    UserData record = parseRecord(new JSONObject(text));
                    deliverUpload(callback, record, null);
                } catch (Exception e) {
                    deliverUpload(callback, null, "上传失败: " + e.getMessage());
                }
            }
        });
    }

    /**
     * 查询某个分组的云榜（分数降序、id 升序，前 20 条）。
     *
     * @param difficulty 难度：easy / normal / hard
     * @param mode       玩法：single / battle
     * @param callback   成功返回成绩列表，失败返回提示信息
     */
    public void query(String difficulty, String mode, QueryCallback callback) {
        HttpUrl url = HttpUrl.get(NetworkConfig.RANKS_URL).newBuilder()
                .addQueryParameter("difficulty", difficulty)
                .addQueryParameter("mode", mode)
                .build();
        Request request = new Request.Builder().url(url).get().build();
        Call call = NetworkClient.getClient().newCall(request);

        final int generation;
        synchronized (lock) {
            if (cancelled) {
                return;
            }
            generation = ++queryGeneration;
            if (queryCall != null) {
                // 查询条件变化：取消上一次查询，只保留最新一次
                queryCall.cancel();
            }
            queryCall = call;
        }

        call.enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (call.isCanceled()) {
                    return;
                }
                deliverQuery(generation, callback, null, "查询失败: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (Response resp = response) {
                    if (!resp.isSuccessful()) {
                        deliverQuery(generation, callback, null,
                                "查询失败: HTTP " + resp.code());
                        return;
                    }
                    String text = resp.body() == null ? "" : resp.body().string();
                    JSONArray array = new JSONArray(text);
                    List<UserData> records = new ArrayList<>();
                    for (int i = 0; i < array.length(); i++) {
                        records.add(parseRecord(array.getJSONObject(i)));
                    }
                    deliverQuery(generation, callback, records, null);
                } catch (Exception e) {
                    deliverQuery(generation, callback, null, "查询失败: " + e.getMessage());
                }
            }
        });
    }

    /**
     * 取消本页面发起的请求，并停止这些请求的后续回调。
     */
    public void cancel() {
        synchronized (lock) {
            cancelled = true;
            if (uploadCall != null) {
                uploadCall.cancel();
                uploadCall = null;
            }
            if (queryCall != null) {
                queryCall.cancel();
                queryCall = null;
            }
        }
    }

    private void deliverUpload(UploadCallback callback, UserData record, String error) {
        if (callback == null) {
            return;
        }
        mainHandler.post(() -> {
            synchronized (lock) {
                if (cancelled) {
                    return;
                }
            }
            if (record != null) {
                callback.onSuccess(record);
            } else {
                callback.onFailure(error);
            }
        });
    }

    private void deliverQuery(int generation, QueryCallback callback,
                              List<UserData> records, String error) {
        if (callback == null) {
            return;
        }
        mainHandler.post(() -> {
            synchronized (lock) {
                if (cancelled || generation != queryGeneration) {
                    return;
                }
            }
            if (records != null) {
                callback.onSuccess(records);
            } else {
                callback.onFailure(error);
            }
        });
    }

    /**
     * 云端记录 JSON → 既有 UserData（id、username、score、time）。
     */
    private static UserData parseRecord(JSONObject json) throws JSONException {
        return new UserData(
                json.getInt("id"),
                json.getString("username"),
                json.getInt("score"),
                json.getString("time"));
    }
}
