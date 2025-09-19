package cn.lazylhxzzy.save_client.service;

import cn.lazylhxzzy.save_client.util.Result;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;

public class ResultService {
    //    private final ObjectMapper mapper;
//
//    public ResultService() {
//        this.mapper = new ObjectMapper();
//    }
    private static final Gson gson = new Gson();
    /**
     * 通用的反序列化方法，将JSON字符串转换为<List<T>>。
     *
     * @param json  JSON字符串
     * @param typeOfT 目标类型的Class对象
     * @param <T>   泛型类型
     * @return 包含的List<T>
     * @throws IOException 如果反序列化失败
     */
    public static <T> Result<T> parseKnownType(String json, Type typeOfT) throws IOException {
        Type type = TypeToken.getParameterized(Result.class, typeOfT).getType();
        return gson.fromJson(json, type);
    }

    public static Result<JsonElement> parseUnknownType(String json) throws IOException {
        Type type = TypeToken.getParameterized(Result.class, JsonElement.class).getType();
        return gson.fromJson(json, type);
    }
    /**
     * 解析 Result<T>，其中 T 为 Object
     * @param json JSON字符串
     * @return 包含的List<Object>
     */
    public static Result<Object> parseAsObject(String json) {
        Type type = TypeToken.getParameterized(Result.class, Object.class).getType();
        return gson.fromJson(json, type);
    }
}
