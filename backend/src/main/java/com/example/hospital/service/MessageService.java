package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import java.util.*;

/** 床旁呼叫、消息和定时提醒。 */
final class MessageService extends HospitalSupport {
  MessageService(StateMapper mapper) { super(mapper); }

  // 无需登录的业务入口；未匹配时交回总入口继续判断。
  Object handlePublic(String method, String path, Map<String, Object> body) throws Exception {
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
    return UNHANDLED;
  }

  // 只有总入口完成身份验证后，才会调用此方法。
  Object handleAuthenticated(String method, String path, Map<String, String[]> params,
      User user, Map<String, Object> body) throws Exception {
    String[] p = path.split("/");
    if (method.equals("GET") && path.equals("/messages")) return rows("messages");
    if (method.equals("GET") && path.equals("/messages/timers")) {
      role(user, "doctor", "nurse");
      return timers().stream().map(this::obj).filter(t -> eq(t.get("status"), "pending")).toList();
    }
    // 新建提醒时将分钟转换成到期时间戳；相同病房、床位和项目的待处理提醒直接复用。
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
    return UNHANDLED;
  }

  /**
   * 找出已到期且仍为 pending 的提醒，生成消息并标记 completed，再保存。
   * synchronized 与 handle 共用同一个对象锁，避免定时线程与请求同时修改共享数据。
   * 消息 ID 固定使用 timer ID，重复检查时可避免再次添加同一条提醒。
   */
  void completeDueTimers() {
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

}
