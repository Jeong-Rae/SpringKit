package io.springkit.workflow.review;

import com.google.gson.JsonParser;
import io.springkit.workflow.infra.Github;

public record Conversation(Github hub) {
  public String createComment(String file) throws Exception {
    return hub.api(
        "issues/" + hub.number() + "/comments", "-X", "POST", "-f", "body=" + hub.body(file));
  }

  public String createReply(String id, String file) throws Exception {
    var number = hub.number();
    check("pulls", number, id, false);
    return hub.api(
        "pulls/" + number + "/comments/" + id + "/replies",
        "-X",
        "POST",
        "-f",
        "body=" + hub.body(file));
  }

  public String updateComment(String id, String file) throws Exception {
    return update("issues", id, file);
  }

  public String updateReply(String id, String file) throws Exception {
    return update("pulls", id, file);
  }

  public String deleteComment(String id) throws Exception {
    return delete("issues", id);
  }

  public String deleteReply(String id) throws Exception {
    return delete("pulls", id);
  }

  private String update(String kind, String id, String file) throws Exception {
    return hub.api(
        check(kind, hub.number(), id, true), "-X", "PATCH", "-f", "body=" + hub.body(file));
  }

  private String delete(String kind, String id) throws Exception {
    return hub.api(check(kind, hub.number(), id, true), "-X", "DELETE");
  }

  private String check(String kind, String number, String id, boolean reply) throws Exception {
    if (!id.matches("[1-9][0-9]*")) throw new IllegalArgumentException("댓글 ID를 확인하세요");
    var path = kind + "/comments/" + id;
    var comment = JsonParser.parseString(hub.api(path)).getAsJsonObject();
    var review = kind.equals("pulls");
    var url = comment.get(review ? "pull_request_url" : "issue_url").getAsString();
    if (!url.endsWith("/repos/" + hub.repo() + "/" + kind + "/" + number)
        || review && reply != comment.has("in_reply_to_id"))
      throw new IllegalArgumentException("PR 또는 댓글 종류 불일치");
    return path;
  }
}
