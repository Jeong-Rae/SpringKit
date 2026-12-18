package io.lyghtkit.workflow.review;

import io.lyghtkit.workflow.infra.Github;

public record ShowReview(Github hub) {
  public String execute() throws Exception {
    var p = hub.pr();
    var id = p.id();
    return io.lyghtkit.workflow.infra.Workspace.JSON.toJson(p)
        + "\n"
        + hub.gh("view", id, "--json", "statusCheckRollup,reviews,comments,reviewDecision")
        + "\n"
        + hub.api("pulls/" + id + "/comments", "--paginate")
        + "\n"
        + hub.gh("diff", id);
  }
}
