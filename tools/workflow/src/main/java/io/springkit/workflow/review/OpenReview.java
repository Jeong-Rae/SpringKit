package io.springkit.workflow.review;

import io.springkit.workflow.infra.Github;

public record OpenReview(Github hub) {
  public String execute(String text, String file) throws Exception {
    var title = hub.title(text);
    var body = hub.description(file);
    var c = hub.change();
    var w = hub.w();
    var base = c.base(w.target);
    if (c.after() != null) new Github(w, w.get(c.after()), hub.repo()).number();
    else if (c.stack() != null && !c.promoted()) w.cmd.git("push", "origin", base);
    hub.push();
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
