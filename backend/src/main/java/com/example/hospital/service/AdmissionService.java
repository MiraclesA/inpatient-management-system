package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import java.util.*;

/** 住院申请、审核与床位分配。 */
final class AdmissionService extends HospitalSupport {
  AdmissionService(StateMapper mapper) { super(mapper); }

  // 无需登录的业务入口；未匹配时交回总入口继续判断。
  Object handlePublic(String method, String path, Map<String, Object> body) throws Exception {
    // 提交住院申请：检查必要信息和重复的待审核申请，再保存为 pending。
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
    return UNHANDLED;
  }

  // 只有总入口完成身份验证后，才会调用此方法。
  Object handleAuthenticated(String method, String path, Map<String, String[]> params,
      User user, Map<String, Object> body) throws Exception {
    String[] p = path.split("/");
    if (method.equals("GET") && path.equals("/admissions")) {
      role(user, "admin", "doctor", "nurse");
      return rows("admissions").stream()
          .map(this::obj)
          .filter(a -> q(params, "status").isEmpty() || eq(a.get("status"), q(params, "status")))
          .toList();
    }
    // 管理员审核住院申请：批准时先校验病床范围、科室和占用情况，再创建病人记录。
    // 处理过程处于 handle 的同步锁内，同一实例中不会同时把同一床位分配两次。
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
    return UNHANDLED;
  }

}
