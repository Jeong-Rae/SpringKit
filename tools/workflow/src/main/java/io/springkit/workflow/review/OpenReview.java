package io.springkit.workflow.review;

import io.springkit.workflow.infra.Github;

public record OpenReview(Github hub) {
  public String execute(String text, String file) throws Exception {
    var title = hub.title(text);
    var body = hub.description(file);
    var c = hub.change();
    var w = hub.w();
    var base = c.base(w.target);
    var previous = hub.find();
    if (previous != null && !"CLOSED".equals(previous.get("state").getAsString()))
      throw new IllegalStateException("기존 PR을 확인하세요. workflow review show");
    if (c.after() != null) new Github(w, w.get(c.after()), hub.repo()).number();
    else if (c.stack() != null && !c.promoted()) w.cmd.git("push", "origin", base);
    hub.push();
    if (previous != null) {
      var id = previous.get("number").getAsString();
      hub.gh("reopen", id);
      if (!previous.get("isDraft").getAsBoolean()) hub.gh("ready", id, "--undo");
      return hub.gh("edit", id, "--base", base, "--title", title, "--body", body);
    }
    return hub.gh(
        "create",
        "--draft",
        "--head",
        c.branch(),
        "--base",
        base,
        "--title",
        title,
        "--body",
        body);
  }
}
