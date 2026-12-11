package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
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
    return UNHANDLED;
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
