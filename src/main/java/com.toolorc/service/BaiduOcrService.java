package com.toolorc.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.toolorc.config.AppConfig;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * 百度AI OCR服务类
 * <p>
 * 封装百度AI通用文字识别API的调用逻辑，包括：
 * <ul>
 *   <li>Access Token的获取和刷新</li>
 *   <li>图片文字的OCR识别</li>
 *   <li>OCR结果的解析</li>
 * </ul>
 * 使用OkHttp作为HTTP客户端，Gson进行JSON解析
 * </p>
 */
public class BaiduOcrService {
    /** 日志记录器，用于记录服务运行状态和错误信息 */
    private static final Logger logger = LoggerFactory.getLogger(BaiduOcrService.class);

    /** 百度AI应用的API Key，用于身份认证 */
    private String apiKey;

    /** 百度AI应用的Secret Key，用于身份认证 */
    private String secretKey;

    /** 访问令牌，用于API请求授权，需要定期刷新 */
    private String accessToken;

    /** HTTP客户端，配置了连接、读取、写入超时时间 */
    private OkHttpClient httpClient;

    /** JSON解析器，用于处理百度API返回的JSON数据 */
    private Gson gson;

    /**
     * 构造方法
     * <p>
     * 初始化百度OCR服务，配置HTTP客户端并获取访问令牌
     * </p>
     *
     * @param apiKey     百度AI应用的API Key
     * @param secretKey  百度AI应用的Secret Key
     * @throws RuntimeException 当获取访问令牌失败时抛出异常
     */
    public BaiduOcrService(String apiKey, String secretKey) {
        this.apiKey = apiKey;
        this.secretKey = secretKey;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(AppConfig.HTTP_CONNECT_TIMEOUT, TimeUnit.SECONDS)
                .readTimeout(AppConfig.HTTP_READ_TIMEOUT, TimeUnit.SECONDS)
                .writeTimeout(AppConfig.HTTP_WRITE_TIMEOUT, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();

        refreshAccessToken();
    }

    /**
     * 刷新访问令牌（Access Token）
     * <p>
     * 使用API Key和Secret Key向百度AI服务器请求新的访问令牌。
     * Access Token是调用百度API的必需凭证，具有有效期限制。
     * </p>
     *
     * @throws RuntimeException 当网络请求失败或返回错误时抛出异常
     */
    private void refreshAccessToken() {
        try {
            String url = AppConfig.BAIDU_TOKEN_URL +
                    "?grant_type=client_credentials&client_id=" + apiKey +
                    "&client_secret=" + secretKey;

            Request request = new Request.Builder()
                    .url(url)
                    .post(RequestBody.create(null, new byte[0]))
                    .build();

            Response response = httpClient.newCall(request).execute();
            if (response.isSuccessful()) {
                JsonObject json = gson.fromJson(response.body().string(), JsonObject.class);
                accessToken = json.get("access_token").getAsString();
                logger.info("百度AI访问令牌获取成功");
            } else {
                logger.error("获取访问令牌失败，HTTP状态码: {}", response.code());
                throw new RuntimeException("获取百度AI访问令牌失败，请检查API密钥是否正确");
            }
        } catch (IOException e) {
            logger.error("刷新访问令牌时发生网络异常，请检查网络连接", e);
            throw new RuntimeException("连接百度AI服务失败，请检查网络连接", e);
        }
    }

    /**
     * 识别图片中的文字内容
     * <p>
     * 将BufferedImage转换为Base64编码，发送到百度AI OCR API进行文字识别，
     * 返回识别出的纯文本内容。
     * </p>
     *
     * @param image 要进行OCR识别的BufferedImage对象
     * @return 识别出的文字内容，每行文字以换行符分隔
     * @throws IOException 当图片处理失败或API请求失败时抛出异常
     */
    public String recognizeText(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        byte[] imageBytes = baos.toByteArray();
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);

        RequestBody body = RequestBody.create(
                MediaType.parse("application/x-www-form-urlencoded"),
                "image=" + java.net.URLEncoder.encode(base64Image, "UTF-8")
        );

        Request request = new Request.Builder()
                .url(AppConfig.BAIDU_OCR_URL + "?access_token=" + accessToken)
                .post(body)
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (response.isSuccessful()) {
                String result = response.body().string();
                logger.debug("OCR API调用成功，响应长度: {} 字符", result.length());
                return parseOcrResult(result);
            } else {
                logger.error("OCR请求失败，HTTP状态码: {}", response.code());
                throw new IOException("OCR请求失败: " + response.code());
            }
        }
    }

    /**
     * 解析OCR API返回的JSON结果
     * <p>
     * 从百度API返回的JSON中提取所有识别到的文字行，拼接成完整的文本字符串。
     * JSON格式示例：{"words_result": [{"words": "第一行"}, {"words": "第二行"}]}
     * </p>
     *
     * @param json OCR API返回的JSON字符串
     * @return 拼接后的完整文本，每行之间用换行符分隔
     */
    private String parseOcrResult(String json) {
        JsonObject jsonObject = gson.fromJson(json, JsonObject.class);
        StringBuilder sb = new StringBuilder();

        if (jsonObject.has("error_code")) {
            logger.error("百度OCR返回错误码: {}, 错误信息: {}",
                    jsonObject.get("error_code").getAsString(),
                    jsonObject.has("error_msg") ? jsonObject.get("error_msg").getAsString() : "未知错误");
            return "";
        }

        if (jsonObject.has("words_result")) {
            jsonObject.getAsJsonArray("words_result").forEach(element -> {
                JsonObject obj = element.getAsJsonObject();
                if (obj.has("words")) {
                    sb.append(obj.get("words").getAsString()).append("\n");
                }
            });
        } else {
            logger.warn("OCR响应中缺少words_result字段，完整响应: {}", json);
        }

        return sb.toString();
    }

}
