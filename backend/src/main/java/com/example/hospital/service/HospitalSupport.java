package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 各业务共用的数据访问和辅助方法。所有写入仍由总入口的同一把锁保护。 */
abstract class HospitalSupport {
  protected static final Object UNHANDLED = new Object();
  protected final StateMapper mapper;

  protected HospitalSupport(StateMapper mapper) { this.mapper = mapper; }

  // 若旧数据没有 timers 字段，首次访问时创建一个空列表。
  protected List<Object> timers() {
    return arr(mapper.state().computeIfAbsent("timers", ignored -> new ArrayList<>()));
  }

  // JSON 读取成 Map/List 后，以下转换方法集中处理泛型强制转换。
  @SuppressWarnings("unchecked")
  protected Map<String, Object> obj(Object o) {
    return (Map<String, Object>) o;
  }

  @SuppressWarnings("unchecked")
  protected List<Object> arr(Object o) {
    return (List<Object>) o;
  }

  // 从共享状态按名称取集合，例如 rows("patients") 取得病人列表。
  protected List<Object> rows(String key) {
    return arr(mapper.state().get(key));
  }

  protected String str(Object x) {
    return x == null ? "" : String.valueOf(x);
  }

  protected boolean eq(Object a, Object b) {
    return Objects.equals(str(a), str(b));
  }

  // 把交替传入的键和值组装成 Map，例如 map("id", 1, "name", "示例")。
  protected Map<String, Object> map(Object... v) {
    Map<String, Object> m = new LinkedHashMap<>();
    for (int i = 0; i < v.length; i += 2) m.put((String) v[i], v[i + 1]);
    return m;
  }

  // 在指定集合中按 id 查找；找不到返回 null。require 则把找不到转成 404。
  protected Map<String, Object> find(String collection, Object id) {
    return rows(collection).stream()
        .map(this::obj)
        .filter(x -> eq(x.get("id"), id))
        .findFirst()
        .orElse(null);
  }

  protected Map<String, Object> require(String collection, Object id, String message) {
    var item = find(collection, id);
    if (item == null) throw new ApiException(404, message);
    return item;
  }

  // HTTP 查询参数可能有多个值；这里取第一个，没有则返回空字符串。
  protected String q(Map<String, String[]> params, String key) {
    return params.containsKey(key) && params.get(key).length > 0 ? params.get(key)[0] : "";
  }

  // UUID 用于生成演示记录 ID；前缀帮助区分申请、病人和消息等记录。
  protected String id(String prefix) {
    return prefix + "-" + UUID.randomUUID();
  }

  protected String now() {
    return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
  }

  // 登录只说明用户身份；执行具体操作前，还要检查该用户角色是否被允许。
  protected void role(User user, String... allowed) {
    if (!Arrays.asList(allowed).contains(user.role())) throw new ApiException(403, "当前角色无权执行此操作");
  }

  // 复制病人信息并补充病房名称、楼栋，避免为展示字段直接修改原始记录。
  protected Map<String, Object> enriched(Map<String, Object> p) {
    Map<String, Object> copy = new LinkedHashMap<>(p);
    Map<String, Object> ward = find("wards", p.get("wardId"));
    copy.put("wardName", ward == null ? "" : ward.get("name"));
    copy.put("building", ward == null ? "" : ward.get("building"));
    return copy;
  }

  // 遍历当前在院病人，判断某个病房和床号的组合是否已被占用。
  protected boolean occupied(Object ward, Object bed) {
    return rows("patients").stream()
        .map(this::obj)
        .anyMatch(p -> eq(p.get("wardId"), ward) && eq(p.get("bed"), bed));
  }

  // 按科室枚举床位；busy 为 true 取已占用床位，为 false 取空床位。
  protected List<Object> beds(boolean busy, String department) {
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

}
