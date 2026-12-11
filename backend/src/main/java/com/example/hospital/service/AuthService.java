package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** 登录、令牌生成与身份校验。演示账号不适用于正式系统。 */
final class AuthService extends HospitalSupport {
  private final ObjectMapper json;
  // 每次启动生成新的签名密钥，因此服务重启后之前的登录令牌会失效。
  private final byte[] jwtKey = new byte[32];
  // 固定账号仅用于演示，正式系统需要独立的用户管理与安全方案。
  private final List<User> users =
      List.of(
          new User(1, "doctor", "张三", "doctor", "主治医生"),
          new User(2, "nurse", "李梅", "nurse", "护士"),
          new User(3, "admin", "王强", "admin", "住院管理人员"));
  private static final String DEMO_HASH =
      "cf9346cc61434b22ae017b65aa51e68e58193a1637d57eca96852a585629909a";

  AuthService(StateMapper mapper, ObjectMapper json) {
    super(mapper);
    this.json = json;
    new SecureRandom().nextBytes(jwtKey);
  }

  Object login(String method, String path, Map<String, Object> body) throws Exception {
    if (method.equals("POST") && path.equals("/auth/login")) {
      User u =
          users.stream()
              .filter(x -> x.username().equals(str(body.get("username"))))
              .findFirst()
              .orElse(null);
      if (u == null || !password(str(body.get("password"))))
        throw new ApiException(401, "用户名或密码错误");
      return map("token", token(u), "user", u);
    }
    return UNHANDLED;
  }

  private String b64(byte[] bytes) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  // 使用 HMAC-SHA256 对令牌内容签名；服务端随后可用同一密钥检查内容是否被篡改。
  private byte[] sign(String text) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(jwtKey, "HmacSHA256"));
    return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
  }

  /** 生成 header.payload.signature 格式的 JWT；载荷记录用户名和 8 小时后的过期时间。 */
  private String token(User u) throws Exception {
    String h = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    String p =
        b64(
            json.writeValueAsBytes(
                map("sub", u.username(), "exp", System.currentTimeMillis() / 1000 + 28800)));
    String v = h + "." + p;
    return v + "." + b64(sign(v));
  }

  /**
   * 从 Authorization: Bearer ... 中取令牌，依次验证格式、签名、过期时间和用户名。
   * 验证成功返回用户；失败统一返回 401。JWT 载荷是编码而非加密，不应放敏感信息。
   */
  User authenticate(String header) throws Exception {
    if (header == null || !header.startsWith("Bearer ")) throw new ApiException(401, "请先登录");
    try {
      String[] p = header.substring(7).split("\\.");
      if (p.length != 3
          || !MessageDigest.isEqual(sign(p[0] + "." + p[1]), Base64.getUrlDecoder().decode(p[2])))
        throw new IllegalArgumentException();
      Map<String, Object> claims = json.readValue(Base64.getUrlDecoder().decode(p[1]), Map.class);
      if (((Number) claims.get("exp")).longValue() < System.currentTimeMillis() / 1000)
        throw new IllegalArgumentException();
      return users.stream()
          .filter(u -> u.username().equals(claims.get("sub")))
          .findFirst()
          .orElseThrow();
    } catch (Exception e) {
      throw new ApiException(401, "登录已失效，请重新登录");
    }
  }

  // 对输入密码运行 PBKDF2，再与演示用的固定摘要比较；finally 中清除字符副本。
  // 固定盐和统一演示密码只适合此示例，不应照搬到正式用户系统。
  private boolean password(String text) throws Exception {
    PBEKeySpec p =
        new PBEKeySpec(
            text.toCharArray(), "hospital-demo-v1".getBytes(StandardCharsets.UTF_8), 120000, 256);
    try {
      return MessageDigest.isEqual(
          SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(p).getEncoded(),
          HexFormat.of().parseHex(DEMO_HASH));
    } finally {
      p.clearPassword();
    }
  }

}
