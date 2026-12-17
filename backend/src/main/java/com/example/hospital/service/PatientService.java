package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import java.util.*;

/** 病人、病房、床位与治疗计划查询。 */
final class PatientService extends HospitalSupport {
  PatientService(StateMapper mapper) { super(mapper); }

  // 无需登录的业务入口；未匹配时交回总入口继续判断。
  Object handlePublic(String method, String path, Map<String, Object> body) throws Exception {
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
    return UNHANDLED;
  }

  // 只有总入口完成身份验证后，才会调用此方法。
  Object handleAuthenticated(String method, String path, Map<String, String[]> params,
      User user, Map<String, Object> body) throws Exception {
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

    // ---- 编辑：药物过敏史（医生 / 护士 / 住院管理人员）----
    // body: { allergy }；填「无」表示无药物过敏。
    if (method.equals("POST") && p.length == 4 && p[1].equals("patients") && p[3].equals("allergy")) {
      role(user, "doctor", "nurse", "admin");
      var patient = require("patients", p[2], "未找到病人");
      String allergy = str(body.get("allergy")).trim();
      if (allergy.isEmpty()) throw new ApiException(400, "请填写药物过敏史，无过敏请填「无」");
      if (allergy.length() > 50) throw new ApiException(400, "药物过敏史不能超过50个字符");
      patient.put("allergy", allergy);
      mapper.save();
      return enriched(patient);
    }

    // ---- 编辑：治疗疗程项目 ----
    // 新增项目 POST /treatment/{patientId}/items  body: { name, timable, days }
    if (method.equals("POST") && p.length == 4 && p[1].equals("treatment") && p[3].equals("items")) {
      role(user, "doctor", "nurse", "admin");
      var plan = editablePlan(require("patients", p[2], "未找到病人"));
      var items = arr(plan.get("items"));
      String name = str(body.get("name")).trim();
      if (name.isEmpty()) throw new ApiException(400, "请填写治疗项目名称");
      if (name.length() > 40) throw new ApiException(400, "治疗项目名称不能超过40个字符");
      if (items.stream().map(this::obj).anyMatch(it -> eq(it.get("name"), name)))
        throw new ApiException(409, "该治疗项目已存在");
      var schedule = new ArrayList<Object>();
      for (int i = 1; i <= planDays(body.get("days")); i++)
        schedule.add(map("day", i, "content", "", "status", "pending"));
      var item =
          map(
              "id", id("T"),
              "name", name,
              "timable", Boolean.TRUE.equals(body.get("timable")),
              "schedule", schedule);
      items.add(item);
      mapper.save();
      return item;
    }

    // 修改项目 POST /treatment/{patientId}/items/{itemId}/update  body: { name, timable }
    if (method.equals("POST")
        && p.length == 6
        && p[1].equals("treatment")
        && p[3].equals("items")
        && p[5].equals("update")) {
      role(user, "doctor", "nurse", "admin");
      var plan = editablePlan(require("patients", p[2], "未找到病人"));
      var items = arr(plan.get("items"));
      var item = requireItem(items, p[4]);
      String name = str(body.get("name")).trim();
      if (name.isEmpty()) throw new ApiException(400, "请填写治疗项目名称");
      if (name.length() > 40) throw new ApiException(400, "治疗项目名称不能超过40个字符");
      if (items.stream().map(this::obj).anyMatch(it -> eq(it.get("name"), name) && !eq(it.get("id"), p[4])))
        throw new ApiException(409, "该治疗项目已存在");
      item.put("name", name);
      item.put("timable", Boolean.TRUE.equals(body.get("timable")));
      mapper.save();
      return item;
    }

    // 删除项目 POST /treatment/{patientId}/items/{itemId}/delete
    if (method.equals("POST")
        && p.length == 6
        && p[1].equals("treatment")
        && p[3].equals("items")
        && p[5].equals("delete")) {
      role(user, "doctor", "nurse", "admin");
      var plan = editablePlan(require("patients", p[2], "未找到病人"));
      var items = arr(plan.get("items"));
      requireItem(items, p[4]);
      items.removeIf(x -> eq(obj(x).get("id"), p[4]));
      mapper.save();
      return map("ok", true);
    }
    return UNHANDLED;
  }

  /** 取可编辑的疗程计划：没有单独保存过时，以默认示例计划为基线写入状态，保证后续修改能持久化。 */
  private Map<String, Object> editablePlan(Map<String, Object> patient) {
    var plans =
        obj(mapper.state().computeIfAbsent("treatmentPlans", ignored -> new LinkedHashMap<>()));
    String key = str(patient.get("id"));
    if (plans.get(key) instanceof Map) {
      var plan = obj(plans.get(key));
      plan.put("items", new ArrayList<>(arr(plan.get("items"))));
      return plan;
    }
    var base = defaultPlan(patient);
    var plan = new LinkedHashMap<String, Object>(base);
    var items = new ArrayList<Object>();
    for (Object value : arr(base.get("items"))) {
      var item = obj(value);
      var copy = new LinkedHashMap<String, Object>(item);
      copy.put("schedule", new ArrayList<>(arr(item.get("schedule"))));
      items.add(copy);
    }
    plan.put("items", items);
    plans.put(key, plan);
    return plan;
  }

  /** 在计划中按 id 查找项目，找不到转 404。 */
  private Map<String, Object> requireItem(List<Object> items, Object itemId) {
    return items.stream()
        .map(this::obj)
        .filter(it -> eq(it.get("id"), itemId))
        .findFirst()
        .orElseThrow(() -> new ApiException(404, "治疗项目不存在"));
  }

  /** 新增项目时生成的排期天数，限制在 1-30 天，默认 5 天。 */
  private int planDays(Object value) {
    try {
      int days = Integer.parseInt(str(value));
      return Math.max(1, Math.min(30, days));
    } catch (NumberFormatException e) {
      return 5;
    }
  }

  // 没有单独保存治疗计划时，返回用于页面展示的示例计划，不代表真实医嘱。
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

}
