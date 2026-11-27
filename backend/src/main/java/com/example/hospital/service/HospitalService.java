package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

/** 演示版业务逻辑。同步保护分床与写入，避免并发占用同一病床。 */
@Service
public class HospitalService {
  public static class ApiException extends RuntimeException {
    public final int status;

    public ApiException(int status, String message) {
      super(message);
      this.status = status;
    }
  }

  private final StateMapper mapper;
  private final ObjectMapper json;
  private final byte[] jwtKey = new byte[32];
  private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
  private final List<User> users =
      List.of(
          new User(1, "doctor", "张三", "doctor", "主治医生"),
          new User(2, "nurse", "李梅", "nurse", "护士"),
          new User(3, "admin", "王强", "admin", "住院管理人员"));
  private static final String DEMO_HASH =
      "cf9346cc61434b22ae017b65aa51e68e58193a1637d57eca96852a585629909a";

  public HospitalService(StateMapper mapper, ObjectMapper json) {
    this.mapper = mapper;
    this.json = json;
    new SecureRandom().nextBytes(jwtKey);
  }

  @PostConstruct
  public void startTimers() {
    scheduler.scheduleWithFixedDelay(this::completeDueTimers, 0, 1, TimeUnit.SECONDS);
  }

  @PreDestroy
  public void stopTimers() {
    scheduler.shutdownNow();
  }

  /** 到期任务与消息同时落盘；重启后可继续处理未完成任务。 */
  private synchronized void completeDueTimers() {
    List<Object> timers = timers();
    boolean changed = false;
    for (Object value : timers) {
      Map<String, Object> timer = obj(value);
      if (eq(timer.get("status"), "pending")
          && ((Number) timer.get("dueAt")).longValue() <= System.currentTimeMillis()) {
        String messageId = "timer-" + timer.get("id");
        if (find("messages", messageId) == null)
          rows("messages")
              .add(
                  0,
                  map(
                      "id",
                      messageId,
                      "type",
                      "timer",
                      "content",
                      timer.get("room")
                          + "房"
                          + timer.get("bed")
                          + "床"
                          + timer.get("itemName")
                          + "结束",
                      "time",
                      now(),
                      "read",
                      false));
        timer.put("status", "completed");
        changed = true;
      }
    }
    if (changed)
      try {
        mapper.save();
      } catch (Exception e) {
        System.err.println("定时提醒保存失败，请检查数据目录");
      }
  }

  private List<Object> timers() {
    return arr(mapper.state().computeIfAbsent("timers", ignored -> new ArrayList<>()));
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> obj(Object o) {
    return (Map<String, Object>) o;
  }

  @SuppressWarnings("unchecked")
  private List<Object> arr(Object o) {
    return (List<Object>) o;
  }

  private List<Object> rows(String key) {
    return arr(mapper.state().get(key));
  }

  private String str(Object x) {
    return x == null ? "" : String.valueOf(x);
  }

  private boolean eq(Object a, Object b) {
    return Objects.equals(str(a), str(b));
  }

  private Map<String, Object> map(Object... v) {
    Map<String, Object> m = new LinkedHashMap<>();
    for (int i = 0; i < v.length; i += 2) m.put((String) v[i], v[i + 1]);
    return m;
  }

  private Map<String, Object> find(String collection, Object id) {
    return rows(collection).stream()
        .map(this::obj)
        .filter(x -> eq(x.get("id"), id))
        .findFirst()
        .orElse(null);
  }

  private Map<String, Object> require(String collection, Object id, String message) {
    var item = find(collection, id);
    if (item == null) throw new ApiException(404, message);
    return item;
  }

  private String q(Map<String, String[]> params, String key) {
    return params.containsKey(key) && params.get(key).length > 0 ? params.get(key)[0] : "";
  }

  private String id(String prefix) {
    return prefix + "-" + UUID.randomUUID();
  }

  private String now() {
    return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
  }

  private String b64(byte[] bytes) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private byte[] sign(String text) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(jwtKey, "HmacSHA256"));
    return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
  }

  private String token(User u) throws Exception {
    String h = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    String p =
        b64(
            json.writeValueAsBytes(
                map("sub", u.username(), "exp", System.currentTimeMillis() / 1000 + 28800)));
    String v = h + "." + p;
    return v + "." + b64(sign(v));
  }

  private User authenticate(String header) throws Exception {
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

  private void role(User user, String... allowed) {
    if (!Arrays.asList(allowed).contains(user.role())) throw new ApiException(403, "当前角色无权执行此操作");
  }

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

  private Map<String, Object> enriched(Map<String, Object> p) {
    Map<String, Object> copy = new LinkedHashMap<>(p);
    Map<String, Object> ward = find("wards", p.get("wardId"));
    copy.put("wardName", ward == null ? "" : ward.get("name"));
    copy.put("building", ward == null ? "" : ward.get("building"));
    return copy;
  }

  private boolean occupied(Object ward, Object bed) {
    return rows("patients").stream()
        .map(this::obj)
        .anyMatch(p -> eq(p.get("wardId"), ward) && eq(p.get("bed"), bed));
  }

  private List<Object> beds(boolean busy, String department) {
    List<Object> result = new ArrayList<>();
    for (Object w : rows("wards")) {
      var ward = obj(w);
      if (!department.isEmpty() && !eq(ward.get("department"), department)) continue;
      for (int i = 1; i <= ((Number) ward.get("bedsCount")).intValue(); i++)
        if (occupied(ward.get("id"), i) == busy)
          result.add(
              map(
                  "wardId",
                  ward.get("id"),
                  "wardName",
                  ward.get("name"),
                  "name",
                  ward.get("name"),
                  "building",
                  ward.get("building"),
                  "bed",
                  i,
                  "department",
                  ward.get("department")));
    }
    return result;
  }

  public synchronized Object handle(
      String method,
      String path,
      Map<String, String[]> params,
      String header,
      Map<String, Object> body)
      throws Exception {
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
    if (method.equals("GET") && path.equals("/public/beds"))
      return beds(true, "").stream()
          .map(this::obj)
          .map(
              b ->
                  map(
                      "wardId",
                      b.get("wardId"),
                      "wardName",
                      b.get("wardName"),
                      "building",
                      b.get("building"),
                      "bed",
                      b.get("bed")))
          .toList();
    if (method.equals("POST") && path.equals("/admissions")) {
      if (str(body.get("name")).isBlank() || str(body.get("phone")).isBlank())
        throw new ApiException(400, "姓名与联系方式为必填项");
      if (rows("admissions").stream()
          .map(this::obj)
          .anyMatch(a -> eq(a.get("name"), body.get("name")) && eq(a.get("status"), "pending")))
        throw new ApiException(409, "您已有一份待审核的申请");
      var record = new LinkedHashMap<>(body);
      record.putAll(
          map(
              "id",
              id("A"),
              "status",
              "pending",
              "applyTime",
              now(),
              "reviewNote",
              "",
              "assigned",
              null));
      rows("admissions").add(0, record);
      mapper.save();
      return record;
    }
    if (method.equals("POST") && path.equals("/discharges")) {
      String ward = str(body.get("wardId")), bed = str(body.get("bed"));
      if (ward.isBlank() || bed.isBlank()) throw new ApiException(400, "请选择病房和病床");
      var patient =
          rows("patients").stream()
              .map(this::obj)
              .filter(x -> eq(x.get("wardId"), ward) && eq(x.get("bed"), bed))
              .findFirst()
              .orElseThrow(() -> new ApiException(404, "该病床暂无在院病人"));
      if (rows("discharges").stream()
          .map(this::obj)
          .anyMatch(
              d ->
                  eq(d.get("patientId"), patient.get("id"))
                      && (eq(d.get("status"), "待主治医生审核") || eq(d.get("status"), "待管理员审核"))))
        throw new ApiException(409, "该病人已有待审核的出院申请");
      var fees =
          map(
              "drug",
              map("label", "药物费用（待核实）", "amount", 0, "paid", false),
              "material",
              map("label", "耗材费用（待核实）", "amount", 0, "paid", false),
              "check",
              map("label", "检查费用（待核实）", "amount", 0, "paid", false));
      var record =
          map(
              "id",
              id("D"),
              "patientId",
              patient.get("id"),
              "applyTime",
              now(),
              "status",
              "待主治医生审核",
              "fees",
              fees,
              "doctorApproved",
              null,
              "doctorNote",
              "",
              "cured",
              Boolean.TRUE.equals(patient.get("cured")),
              "reviewNote",
              "费用金额待核实，演示数据不代表实际收费");
      rows("discharges").add(0, record);
      mapper.save();
      return record;
    }
    if (method.equals("POST") && path.equals("/messages/call")) {
      if (str(body.get("room")).isBlank() || str(body.get("bed")).isBlank())
        throw new ApiException(400, "请选择病房与病床");
      var n =
          map(
              "id",
              id("M"),
              "type",
              "call",
              "content",
              body.get("room")
                  + "房"
                  + body.get("bed")
                  + "床病人呼叫"
                  + (eq(body.get("target"), "doctor") ? "医生" : "护士"),
              "time",
              now(),
              "read",
              false);
      rows("messages").add(0, n);
      mapper.save();
      return n;
    }
    User user = authenticate(header);
    if (method.equals("GET") && path.equals("/patients")) {
      return rows("patients").stream()
          .map(this::obj)
          .filter(
              p -> {
                String k = q(params, "keyword");
                return (k.isBlank()
                        || str(p.get("name")).contains(k)
                        || str(p.get("phone")).contains(k))
                    && (q(params, "disease").isBlank()
                        || eq(p.get("disease"), q(params, "disease")))
                    && (q(params, "allergy").isBlank()
                        || eq(p.get("allergy"), q(params, "allergy")))
                    && (q(params, "department").isBlank()
                        || eq(p.get("department"), q(params, "department")));
              })
          .map(this::enriched)
          .toList();
    }
    String[] p = path.split("/");
    if (method.equals("GET") && p.length == 3 && p[1].equals("patients"))
      return enriched(require("patients", p[2], "未找到病人"));
    if (method.equals("GET") && path.equals("/wards"))
      return rows("wards").stream()
          .map(this::obj)
          .map(
              w -> {
                var x = new LinkedHashMap<>(w);
                long count =
                    rows("patients").stream()
                        .map(this::obj)
                        .filter(a -> eq(a.get("wardId"), w.get("id")))
                        .count();
                x.put("occupied", count);
                x.put("available", ((Number) w.get("bedsCount")).intValue() - count);
                return x;
              })
          .toList();
    if (method.equals("GET") && p.length == 4 && p[1].equals("wards") && p[3].equals("beds")) {
      var w = require("wards", p[2], "病房不存在");
      List<Object> result = new ArrayList<>();
      for (int i = 1; i <= ((Number) w.get("bedsCount")).intValue(); i++) {
        final int bed = i;
        var patient =
            rows("patients").stream()
                .map(this::obj)
                .filter(a -> eq(a.get("wardId"), w.get("id")) && eq(a.get("bed"), bed))
                .findFirst()
                .orElse(null);
        result.add(map("bed", i, "patient", patient));
      }
      return map("ward", w, "beds", result);
    }
    if (method.equals("GET") && path.equals("/beds/available"))
      return beds(false, q(params, "department"));
    if (method.equals("GET") && p.length == 3 && p[1].equals("treatment")) {
      var patient = require("patients", p[2], "未找到病人");
      var plans = obj(mapper.state().get("treatmentPlans"));
      if (plans.containsKey(p[2])) return plans.get(p[2]);
      return defaultPlan(patient);
    }
    if (method.equals("GET") && path.equals("/admissions")) {
      role(user, "admin", "doctor", "nurse");
      return rows("admissions").stream()
          .map(this::obj)
          .filter(a -> q(params, "status").isEmpty() || eq(a.get("status"), q(params, "status")))
          .toList();
    }
    if (method.equals("POST")
        && p.length == 4
        && p[1].equals("admissions")
        && p[3].equals("review")) {
      role(user, "admin");
      var a = require("admissions", p[2], "申请不存在");
      if (!eq(a.get("status"), "pending")) throw new ApiException(409, "该申请已完成审核");
      if (Boolean.TRUE.equals(body.get("approve"))) {
        if (!(body.get("assigned") instanceof Map)) throw new ApiException(400, "请先指定病床");
        var assignment = obj(body.get("assigned"));
        var w = require("wards", assignment.get("wardId"), "病房不存在");
        int bed;
        try {
          bed = Integer.parseInt(str(assignment.get("bed")));
        } catch (Exception e) {
          throw new ApiException(400, "病床编号无效");
        }
        if (bed < 1 || bed > ((Number) w.get("bedsCount")).intValue())
          throw new ApiException(400, "病床编号无效");
        if (!eq(w.get("department"), a.get("department")))
          throw new ApiException(409, "病房科室与申请不一致");
        if (occupied(w.get("id"), bed)) throw new ApiException(409, "该病床已被占用");
        var patient =
            map(
                "id",
                id("P"),
                "name",
                a.get("name"),
                "age",
                a.get("age"),
                "gender",
                a.get("gender"),
                "phone",
                a.get("phone"),
                "address",
                a.get("address"),
                "disease",
                "待检查",
                "symptoms",
                a.get("symptom"),
                "allergy",
                "待核实",
                "department",
                a.get("department"),
                "wardId",
                w.get("id"),
                "bed",
                bed,
                "doctor",
                "待分配",
                "admissionDate",
                java.time.LocalDate.now().toString(),
                "cured",
                false);
        rows("patients").add(patient);
        a.put("status", "approved");
        a.put("assigned", map("wardId", w.get("id"), "bed", bed));
        a.put("reviewNote", str(body.get("note")).isBlank() ? "审核通过，已安排病床" : body.get("note"));
      } else {
        a.put("status", "rejected");
        a.put("reviewNote", str(body.get("note")).isBlank() ? "不符合住院条件" : body.get("note"));
      }
      mapper.save();
      return a;
    }
    if (method.equals("GET") && path.equals("/discharges")) {
      role(user, "doctor", "admin", "nurse");
      return rows("discharges").stream()
          .map(this::obj)
          .filter(d -> q(params, "status").isEmpty() || eq(d.get("status"), q(params, "status")))
          .map(
              d -> {
                var copy = new LinkedHashMap<>(d);
                var patient = find("patients", d.get("patientId"));
                copy.put("patient", patient == null ? null : enriched(patient));
                return copy;
              })
          .toList();
    }
    if (method.equals("POST") && p.length == 4 && p[1].equals("discharges"))
      return discharge(user, p[2], p[3], body);
    if (method.equals("GET") && path.equals("/messages")) return rows("messages");
    if (method.equals("GET") && path.equals("/messages/timers")) {
      role(user, "doctor", "nurse");
      return timers().stream().map(this::obj).filter(t -> eq(t.get("status"), "pending")).toList();
    }
    if (method.equals("POST") && path.equals("/messages/timers")) {
      role(user, "doctor", "nurse");
      String room = str(body.get("room")).trim(),
          bed = str(body.get("bed")).trim(),
          item = str(body.get("itemName")).trim();
      double minutes;
      try {
        minutes = Double.parseDouble(str(body.get("minutes")));
      } catch (Exception e) {
        throw new ApiException(400, "请输入有效的分钟数");
      }
      if (room.isEmpty()
          || bed.isEmpty()
          || item.isEmpty()
          || !Double.isFinite(minutes)
          || minutes <= 0
          || minutes > 1440) throw new ApiException(400, "请填写有效的病房、床位、项目和分钟数");
      var existing =
          timers().stream()
              .map(this::obj)
              .filter(
                  t ->
                      eq(t.get("status"), "pending")
                          && eq(t.get("room"), room)
                          && eq(t.get("bed"), bed)
                          && eq(t.get("itemName"), item))
              .findFirst();
      if (existing.isPresent()) return existing.get();
      var timer =
          map(
              "id",
              id("T"),
              "room",
              room,
              "bed",
              bed,
              "itemName",
              item,
              "dueAt",
              System.currentTimeMillis() + (long) (minutes * 60000),
              "status",
              "pending");
      timers().add(timer);
      mapper.save();
      return timer;
    }
    if (method.equals("POST")
        && p.length == 5
        && p[1].equals("messages")
        && p[2].equals("timers")
        && p[4].equals("cancel")) {
      role(user, "doctor", "nurse");
      var timer =
          timers().stream()
              .map(this::obj)
              .filter(t -> eq(t.get("id"), p[3]))
              .findFirst()
              .orElseThrow(() -> new ApiException(404, "提醒不存在"));
      if (!eq(timer.get("status"), "pending")) throw new ApiException(409, "提醒已结束");
      timer.put("status", "cancelled");
      mapper.save();
      return true;
    }
    if (method.equals("POST") && path.equals("/messages/timer")) {
      role(user, "doctor", "nurse");
      var n =
          map(
              "id",
              id("M"),
              "type",
              "timer",
              "content",
              body.getOrDefault("content", "治疗提醒"),
              "time",
              now(),
              "read",
              false);
      rows("messages").add(0, n);
      mapper.save();
      return n;
    }
    if (method.equals("POST") && path.equals("/messages/read-all")) {
      role(user, "doctor", "nurse");
      rows("messages").forEach(x -> obj(x).put("read", true));
      mapper.save();
      return true;
    }
    if (method.equals("POST") && p.length == 4 && p[1].equals("messages") && p[3].equals("read")) {
      role(user, "doctor", "nurse");
      require("messages", p[2], "消息不存在").put("read", true);
      mapper.save();
      return true;
    }
    if (method.equals("GET") && path.equals("/checks")) {
      role(user, "doctor", "nurse");
      var result =
          rows("checkRecords").stream()
              .map(this::obj)
              .filter(
                  c ->
                      q(params, "patientId").isBlank()
                          || eq(c.get("patientId"), q(params, "patientId")))
              .collect(Collectors.toCollection(ArrayList::new));
      Collections.reverse(result);
      return result;
    }
    if (method.equals("POST") && path.equals("/checks")) {
      role(user, "doctor");
      var patient = require("patients", body.get("patientId"), "请选择病人");
      String content = str(body.get("content")).trim();
      if (content.isEmpty()) throw new ApiException(400, "请填写检查结果");
      var record =
          map(
              "id",
              id("C"),
              "patientId",
              patient.get("id"),
              "patientName",
              patient.get("name"),
              "doctor",
              user.name(),
              "time",
              now(),
              "content",
              content);
      rows("checkRecords").add(record);
      mapper.save();
      return record;
    }
    throw new ApiException(404, "接口不存在");
  }

  private Map<String, Object> defaultPlan(Map<String, Object> patient) {
    return map(
        "startDate",
        patient.get("admissionDate"),
        "dischargeReady",
        Boolean.TRUE.equals(patient.get("cured")),
        "items",
        List.of(
            map(
                "id",
                "T1",
                "name",
                "按医嘱用药",
                "timable",
                false,
                "schedule",
                List.of(
                    map("day", 1, "content", "遵医嘱执行", "status", "done"),
                    map("day", 2, "content", "遵医嘱执行", "status", "done"),
                    map("day", 3, "content", "遵医嘱执行", "status", "doing"))),
            map(
                "id",
                "T2",
                "name",
                "生命体征监测",
                "timable",
                false,
                "schedule",
                List.of(
                    map("day", 1, "content", "每日两次", "status", "done"),
                    map("day", 2, "content", "每日两次", "status", "done"),
                    map("day", 3, "content", "每日两次", "status", "doing"))),
            map(
                "id",
                "T3",
                "name",
                "张三医生查房",
                "timable",
                false,
                "schedule",
                List.of(
                    map("day", 1, "content", "常规查房", "status", "done"),
                    map("day", 3, "content", "评估病情", "status", "pending")))));
  }

  private Object discharge(User user, String id, String action, Map<String, Object> body)
      throws Exception {
    var d = require("discharges", id, "出院申请不存在");
    if (action.equals("doctor-review")) {
      role(user, "doctor");
      if (!eq(d.get("status"), "待主治医生审核")) throw new ApiException(409, "当前节点不可由主治医生审核");
      boolean approve = Boolean.TRUE.equals(body.get("approve"));
      if (approve
          && !Boolean.TRUE.equals(d.get("cured"))
          && !Boolean.TRUE.equals(body.get("curedAgreed")))
        throw new ApiException(409, "未治愈时需确认协商同意");
      d.put("doctorApproved", approve);
      d.put(
          "doctorNote",
          str(body.get("note")).isBlank() ? (approve ? "同意出院" : "不同意出院") : body.get("note"));
      d.put("status", approve ? "待管理员审核" : "已驳回");
    } else if (action.equals("pay-fee")) {
      role(user, "admin");
      var fees = obj(d.get("fees"));
      if (!fees.containsKey(str(body.get("feeKey")))) throw new ApiException(400, "费用项不存在");
      obj(fees.get(str(body.get("feeKey")))).put("paid", true);
    } else if (action.equals("admin-review")) {
      role(user, "admin");
      if (!eq(d.get("status"), "待管理员审核")) throw new ApiException(409, "当前节点不可由住院管理人员审核");
      if (Boolean.TRUE.equals(body.get("approve"))) {
        if (!Boolean.TRUE.equals(d.get("doctorApproved")))
          throw new ApiException(409, "主治医生尚未同意出院");
        if (obj(d.get("fees")).values().stream()
            .map(this::obj)
            .anyMatch(f -> !Boolean.TRUE.equals(f.get("paid"))))
          throw new ApiException(409, "住院费尚未缴清，不能通过");
        d.put("status", "已通过");
        d.put("reviewNote", "费用已缴清且主治医生同意，准予出院");
        rows("patients").removeIf(x -> eq(obj(x).get("id"), d.get("patientId")));
      } else {
        d.put("status", "已驳回");
        d.put("reviewNote", body.getOrDefault("note", "审核未通过"));
      }
    } else throw new ApiException(404, "接口不存在");
    mapper.save();
    return d;
  }
}
